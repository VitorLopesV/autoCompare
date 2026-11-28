import { describe, expect, it, vi } from 'vitest';
import { api, ApiError, onUnauthorized, tokenStore } from './api';

function respond(status: number, body?: unknown) {
  return vi.fn().mockResolvedValue(
    new Response(body === undefined ? null : JSON.stringify(body), {
      status,
      headers: body === undefined ? {} : { 'content-type': 'application/json' },
    }),
  );
}

describe('cliente da API', () => {
  it('prefixa /api e envia o token', async () => {
    const fetchMock = respond(200, { ok: true });
    vi.stubGlobal('fetch', fetchMock);
    tokenStore.set('abc');
    await expect(api.post('/veiculos', { marca: 'Honda' })).resolves.toEqual({ ok: true });
    const [url, init] = fetchMock.mock.calls[0];
    expect(url).toBe('/api/veiculos');
    expect(new Headers(init.headers).get('Authorization')).toBe('Bearer abc');
    expect(init.body).toBe('{"marca":"Honda"}');
  });

  it('usa a mensagem do servidor ou uma mensagem padrão em português', async () => {
    vi.stubGlobal('fetch', respond(422, { message: 'Ano inválido.' }));
    await expect(api.get('/x')).rejects.toMatchObject({ status: 422, message: 'Ano inválido.' });

    vi.stubGlobal('fetch', respond(500));
    await expect(api.get('/x')).rejects.toMatchObject({
      status: 500,
      message: expect.stringContaining('servidor'),
    });
  });

  it('converte falha de rede em ApiError com status 0', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')));
    const err = await api.get('/x').catch((e: unknown) => e);
    expect(err).toBeInstanceOf(ApiError);
    expect((err as ApiError).isNetwork).toBe(true);
  });

  it('em 401 apaga o token e avisa quem escuta', async () => {
    vi.stubGlobal('fetch', respond(401));
    tokenStore.set('velho');
    const listener = vi.fn();
    const stop = onUnauthorized(listener);
    await expect(api.get('/x')).rejects.toMatchObject({ status: 401 });
    expect(listener).toHaveBeenCalledTimes(1);
    expect(tokenStore.get()).toBeNull();
    stop();
  });

  it('204 devolve undefined', async () => {
    vi.stubGlobal('fetch', respond(204));
    await expect(api.delete('/x/1')).resolves.toBeUndefined();
  });
});
