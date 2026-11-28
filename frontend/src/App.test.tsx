import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { createMemoryRouter, RouterProvider } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import { AppProviders, routes } from './App';
import { createQueryClient } from './lib/queryClient';

function renderApp(path: string) {
  const router = createMemoryRouter(routes, { initialEntries: [path] });
  render(
    <AppProviders client={createQueryClient()}>
      <RouterProvider router={router} />
    </AppProviders>,
  );
  return router;
}

describe('navegação', () => {
  it('abre direto no painel Veículos, sem tela de login', () => {
    const router = renderApp('/');
    expect(screen.getByRole('heading', { name: 'Veículos', level: 1 })).toBeInTheDocument();
    expect(router.state.location.pathname).toBe('/veiculos');
    expect(screen.queryByLabelText(/senha/i)).not.toBeInTheDocument();
  });

  it('navega entre os três painéis, sem Dashboard', async () => {
    const user = userEvent.setup();
    renderApp('/veiculos');
    const nav = screen.getByRole('navigation', { name: 'Painéis' });
    const links = within(nav)
      .getAllByRole('link')
      .map((l) => l.textContent);
    expect(links).toEqual(['Veículos', 'Financeiro', 'Comparador']);

    await user.click(within(nav).getByRole('link', { name: 'Comparador' }));
    expect(screen.getByRole('heading', { name: 'Comparador', level: 1 })).toBeInTheDocument();
    expect(within(nav).getByRole('link', { name: 'Comparador' })).toHaveClass('is-active');

    await user.click(within(nav).getByRole('link', { name: 'Financeiro' }));
    expect(screen.getByRole('heading', { name: 'Financeiro', level: 1 })).toBeInTheDocument();
  });

  it('endereço desconhecido volta para Veículos', () => {
    const router = renderApp('/dashboard');
    expect(router.state.location.pathname).toBe('/veiculos');
  });

  it('abre os modais do painel', async () => {
    const user = userEvent.setup();
    renderApp('/veiculos');
    await user.click(screen.getAllByRole('button', { name: 'Novo veículo' })[0]);
    expect(screen.getByRole('dialog', { name: 'Novo veículo' })).toBeInTheDocument();
  });
});
