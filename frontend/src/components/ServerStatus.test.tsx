import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { createMemoryRouter, RouterProvider } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { AppProviders, routes } from '../App';
import { createQueryClient } from '../lib/queryClient';

function renderApp() {
  const router = createMemoryRouter(routes, { initialEntries: ['/veiculos'] });
  render(
    <AppProviders client={createQueryClient()}>
      <RouterProvider router={router} />
    </AppProviders>,
  );
}

const json = (status: number, body: unknown) =>
  new Response(JSON.stringify(body), { status, headers: { 'content-type': 'application/json' } });

describe('estado do servidor', () => {
  it('mostra servidor conectado quando o back-end responde', async () => {
    // O painel Veículos também consulta a API: cada chamada recebe uma resposta nova.
    vi.stubGlobal(
      'fetch',
      vi
        .fn()
        .mockImplementation(async () =>
          json(200, { status: 'ok', banco: 'ok', itens: [], pagina: 0, tamanho: 20, total: 0 }),
        ),
    );
    renderApp();
    expect(await screen.findByText('Servidor conectado')).toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('avisa como ligar o back-end quando ele está desligado e tenta de novo', async () => {
    const fetchMock = vi.fn().mockRejectedValue(new TypeError('Failed to fetch'));
    vi.stubGlobal('fetch', fetchMock);
    const user = userEvent.setup();
    renderApp();
    const alert = await screen.findByRole('alert');
    expect(alert).toHaveTextContent('Servidor desligado');
    expect(alert).toHaveTextContent('mvnw spring-boot:run');

    fetchMock.mockResolvedValue(json(200, { status: 'ok', banco: 'ok' }));
    await user.click(screen.getByRole('button', { name: 'Tentar de novo' }));
    expect(await screen.findByText('Servidor conectado')).toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('diferencia banco desligado de servidor desligado', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(json(503, { status: 'erro', banco: 'indisponivel' })),
    );
    renderApp();
    expect(await screen.findByRole('alert')).toHaveTextContent('Banco de dados desligado');
  });
});
