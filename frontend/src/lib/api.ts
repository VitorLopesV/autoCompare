import { mockFetch } from './mockApi';

/**
 * Cliente HTTP do AutoCompare.
 *
 * - Prefixa `/api` e envia o token de sessão no cabeçalho Authorization.
 * - Converte respostas de erro em `ApiError` com uma mensagem pronta para a tela.
 * - Uma resposta 401 encerra a sessão (o AuthProvider escuta `onUnauthorized`).
 */

export const API_BASE = '/api';
const TOKEN_KEY = 'autocompare.token';

export class ApiError extends Error {
  readonly status: number;
  readonly details?: unknown;
  constructor(status: number, message: string, details?: unknown) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.details = details;
  }
  get isUnauthorized() {
    return this.status === 401;
  }
  get isNetwork() {
    return this.status === 0;
  }
}

export const tokenStore = {
  get: () => localStorage.getItem(TOKEN_KEY),
  set: (token: string) => localStorage.setItem(TOKEN_KEY, token),
  clear: () => localStorage.removeItem(TOKEN_KEY),
};

type UnauthorizedListener = () => void;
const unauthorizedListeners = new Set<UnauthorizedListener>();

/** Avisa quando o back-end recusar o token (sessão expirada). Devolve a função para cancelar. */
export function onUnauthorized(listener: UnauthorizedListener) {
  unauthorizedListeners.add(listener);
  return () => {
    unauthorizedListeners.delete(listener);
  };
}

const DEFAULT_MESSAGES: Record<number, string> = {
  0: 'Sem conexão com o servidor. Verifique a internet e tente de novo.',
  400: 'Alguns dados não foram aceitos. Revise e tente de novo.',
  401: 'Sua sessão expirou. Entre de novo para continuar.',
  403: 'Você não tem permissão para fazer isso.',
  404: 'Não encontramos o que você procurou.',
  409: 'Esse registro foi alterado por outra ação. Recarregue e tente de novo.',
  422: 'Alguns dados não foram aceitos. Revise e tente de novo.',
  500: 'O servidor teve um problema. Seus dados estão seguros; tente de novo em instantes.',
};

export function messageForStatus(status: number) {
  return (
    DEFAULT_MESSAGES[status] ??
    (status >= 500 ? DEFAULT_MESSAGES[500] : 'Algo deu errado. Tente de novo.')
  );
}

function isMockEnabled() {
  return import.meta.env.VITE_API_MOCK === 'true';
}

export type RequestOptions = Omit<RequestInit, 'body'> & {
  body?: unknown;
  /** Não encerra a sessão em 401 (ex.: o próprio login com senha errada). */
  skipAuthRedirect?: boolean;
};

export async function apiFetch<T>(
  path: string,
  { body, headers, skipAuthRedirect, ...init }: RequestOptions = {},
): Promise<T> {
  const token = tokenStore.get();
  const finalHeaders = new Headers(headers);
  finalHeaders.set('Accept', 'application/json');
  if (body !== undefined && !(body instanceof FormData))
    finalHeaders.set('Content-Type', 'application/json');
  if (token) finalHeaders.set('Authorization', `Bearer ${token}`);

  const url = `${API_BASE}${path.startsWith('/') ? path : `/${path}`}`;
  const request: RequestInit = {
    ...init,
    headers: finalHeaders,
    body: body === undefined ? undefined : body instanceof FormData ? body : JSON.stringify(body),
  };

  let response: Response;
  try {
    response = isMockEnabled() ? await mockFetch(url, request) : await fetch(url, request);
  } catch (err) {
    if (err instanceof DOMException && err.name === 'AbortError') throw err;
    throw new ApiError(0, messageForStatus(0));
  }

  if (response.status === 204) return undefined as T;

  const isJson = response.headers.get('content-type')?.includes('application/json');
  const payload: unknown = isJson
    ? await response.json().catch(() => null)
    : await response.text().catch(() => null);

  if (!response.ok) {
    if (response.status === 401 && !skipAuthRedirect) {
      tokenStore.clear();
      unauthorizedListeners.forEach((l) => l());
    }
    const serverMessage =
      payload &&
      typeof payload === 'object' &&
      'message' in payload &&
      typeof payload.message === 'string'
        ? payload.message
        : null;
    throw new ApiError(
      response.status,
      serverMessage ?? messageForStatus(response.status),
      payload,
    );
  }

  return payload as T;
}

export const api = {
  get: <T>(path: string, init?: RequestOptions) => apiFetch<T>(path, { ...init, method: 'GET' }),
  post: <T>(path: string, body?: unknown, init?: RequestOptions) =>
    apiFetch<T>(path, { ...init, method: 'POST', body }),
  put: <T>(path: string, body?: unknown, init?: RequestOptions) =>
    apiFetch<T>(path, { ...init, method: 'PUT', body }),
  patch: <T>(path: string, body?: unknown, init?: RequestOptions) =>
    apiFetch<T>(path, { ...init, method: 'PATCH', body }),
  delete: <T = void>(path: string, init?: RequestOptions) =>
    apiFetch<T>(path, { ...init, method: 'DELETE' }),
};

/** Mensagem amigável para qualquer erro (ApiError, erro de rede ou desconhecido). */
export function errorMessage(error: unknown): string {
  if (error instanceof ApiError) return error.message;
  return 'Algo deu errado. Tente de novo.';
}
