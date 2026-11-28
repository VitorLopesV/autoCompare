/**
 * API simulada no navegador, ligada com VITE_API_MOCK=true.
 *
 * Existe só para o front-end rodar antes do back-end de autenticação (#4) ficar pronto.
 * Contrato assumido (ajuste aqui e em `auth/` quando o back-end definir o seu):
 *   POST /api/auth/login  { email, senha } → 200 { token, usuario: { id, nome, email } } | 401
 *   GET  /api/auth/me     (Authorization: Bearer) → 200 { id, nome, email } | 401
 *   POST /api/auth/logout → 204
 * Qualquer e-mail válido com senha preenchida entra.
 */

const SESSION_KEY = 'autocompare.mock.session';

type MockUser = { id: string; nome: string; email: string };

function json(status: number, body: unknown) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'content-type': 'application/json' },
  });
}

function nameFromEmail(email: string) {
  const local = email
    .split('@')[0]
    .replace(/[._-]+/g, ' ')
    .trim();
  return local ? local.replace(/\b\w/g, (c) => c.toUpperCase()) : 'Usuário';
}

const delay = (ms: number) => new Promise((r) => setTimeout(r, ms));

export async function mockFetch(url: string, init: RequestInit): Promise<Response> {
  await delay(import.meta.env.MODE === 'test' ? 0 : 350);
  const method = (init.method ?? 'GET').toUpperCase();
  const path = url.replace(/^\/api/, '');
  const auth = new Headers(init.headers).get('Authorization');
  const session = (() => {
    try {
      return JSON.parse(localStorage.getItem(SESSION_KEY) ?? 'null') as {
        token: string;
        usuario: MockUser;
      } | null;
    } catch {
      return null;
    }
  })();

  if (method === 'POST' && path === '/auth/login') {
    const body = JSON.parse(String(init.body ?? '{}')) as { email?: string; senha?: string };
    const email = body.email?.trim() ?? '';
    if (!/^\S+@\S+\.\S+$/.test(email) || !body.senha) {
      return json(401, { message: 'E-mail ou senha incorretos.' });
    }
    const usuario = { id: 'mock-1', nome: nameFromEmail(email), email };
    const token = `mock.${crypto.randomUUID()}`;
    localStorage.setItem(SESSION_KEY, JSON.stringify({ token, usuario }));
    return json(200, { token, usuario });
  }

  if (method === 'POST' && path === '/auth/logout') {
    localStorage.removeItem(SESSION_KEY);
    return new Response(null, { status: 204 });
  }

  if (!session || auth !== `Bearer ${session.token}`) {
    return json(401, { message: 'Sua sessão expirou. Entre de novo para continuar.' });
  }

  if (method === 'GET' && path === '/auth/me') return json(200, session.usuario);

  return json(404, { message: 'Este recurso ainda não existe na API simulada.' });
}
