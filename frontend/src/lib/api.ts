/**
 * Cliente HTTP do AutoCompare.
 *
 * - Em desenvolvimento chama `/api`, que o Vite repassa para o back-end.
 * - No site publicado (Vercel) chama `VITE_API_URL` (http://localhost:8080/api): o back-end
 *   roda no computador de quem usa o AutoCompare.
 * - Converte respostas de erro em `ApiError` com uma mensagem pronta para a tela.
 */

export const API_BASE = (import.meta.env.VITE_API_URL || '/api').replace(/\/$/, '');

export class ApiError extends Error {
  readonly status: number;
  readonly details?: unknown;
  constructor(status: number, message: string, details?: unknown) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.details = details;
  }
  get isNetwork() {
    return this.status === 0;
  }
}

const DEFAULT_MESSAGES: Record<number, string> = {
  0: 'Sem conexão com o servidor. Verifique a internet e tente de novo.',
  400: 'Alguns dados não foram aceitos. Revise e tente de novo.',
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

export type RequestOptions = Omit<RequestInit, 'body'> & { body?: unknown };

export async function apiFetch<T>(
  path: string,
  { body, headers, ...init }: RequestOptions = {},
): Promise<T> {
  const finalHeaders = new Headers(headers);
  finalHeaders.set('Accept', 'application/json');
  if (body !== undefined && !(body instanceof FormData))
    finalHeaders.set('Content-Type', 'application/json');

  const url = `${API_BASE}${path.startsWith('/') ? path : `/${path}`}`;
  const request: RequestInit = {
    ...init,
    headers: finalHeaders,
    body: body === undefined ? undefined : body instanceof FormData ? body : JSON.stringify(body),
  };

  let response: Response;
  try {
    response = await fetch(url, request);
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
