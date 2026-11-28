import { vi } from 'vitest';

export type Chamada = { metodo: string; caminho: string; query: URLSearchParams; corpo: unknown };

type Resposta = object | string | number | boolean | null | undefined;

/** Resposta com status diferente de 200 (ex.: `falha(400, { message, fields })`). */
export function falha(status: number, corpo: unknown = { message: 'Erro' }): Resposta {
  return { __status: status, corpo };
}

type Handler = (chamada: Chamada) => Resposta | Promise<Resposta>;

/**
 * Simula a API do back-end. As rotas são `"GET /veiculos"` (sem `/api` e sem query) e o valor
 * é a resposta JSON ou uma função que a calcula. Devolve a lista de chamadas feitas.
 */
export function mockApi(rotas: Record<string, Resposta | Handler>) {
  const chamadas: Chamada[] = [];
  const fetchFalso = vi.fn(async (entrada: RequestInfo | URL, init?: RequestInit) => {
    const url = new URL(String(entrada), 'http://localhost');
    const metodo = (init?.method ?? 'GET').toUpperCase();
    const caminho = url.pathname.replace(/^\/api/, '');
    let corpo: unknown = undefined;
    if (typeof init?.body === 'string') corpo = JSON.parse(init.body);
    else if (init?.body instanceof FormData) corpo = init.body;
    const chamada: Chamada = { metodo, caminho, query: url.searchParams, corpo };
    chamadas.push(chamada);

    const chave = `${metodo} ${caminho}`;
    const achada =
      chave in rotas
        ? chave
        : Object.keys(rotas).find((padrao) => {
            const [m, c] = padrao.split(' ');
            if (m !== metodo || !c.includes(':')) return false;
            const regex = new RegExp(`^${c.replace(/:[^/]+/g, '[^/]+')}$`);
            return regex.test(caminho);
          });
    if (!achada) {
      return new Response(JSON.stringify({ message: `Sem rota simulada: ${chave}` }), {
        status: 404,
        headers: { 'content-type': 'application/json' },
      });
    }
    const definicao = rotas[achada];
    const resposta =
      typeof definicao === 'function' ? await (definicao as Handler)(chamada) : definicao;
    if (resposta && typeof resposta === 'object' && '__status' in resposta) {
      const { __status, corpo: c } = resposta as { __status: number; corpo?: unknown };
      return new Response(c === undefined ? null : JSON.stringify(c), {
        status: __status,
        headers: { 'content-type': 'application/json' },
      });
    }
    if (resposta === undefined) return new Response(null, { status: 204 });
    return new Response(JSON.stringify(resposta), {
      status: metodo === 'POST' && !caminho.endsWith('/calcular') ? 201 : 200,
      headers: { 'content-type': 'application/json' },
    });
  });
  vi.stubGlobal('fetch', fetchFalso);
  return {
    chamadas,
    doTipo: (metodo: string, caminho: string) =>
      chamadas.filter((c) => c.metodo === metodo && c.caminho === caminho),
  };
}

export const pagina = <T>(
  itens: T[],
  extra: { total?: number; pagina?: number; tamanho?: number } = {},
) => ({
  itens,
  pagina: extra.pagina ?? 0,
  tamanho: extra.tamanho ?? 20,
  total: extra.total ?? itens.length,
});
