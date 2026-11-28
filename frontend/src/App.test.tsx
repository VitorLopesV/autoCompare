import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { createMemoryRouter, RouterProvider } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { AppProviders, routes } from './App';
import { createQueryClient } from './lib/queryClient';

function renderApp(path: string) {
  vi.stubEnv('VITE_API_MOCK', 'true');
  const router = createMemoryRouter(routes, { initialEntries: [path] });
  const view = render(
    <AppProviders client={createQueryClient()}>
      <RouterProvider router={router} />
    </AppProviders>,
  );
  return { router, ...view };
}

async function login(user: ReturnType<typeof userEvent.setup>) {
  await user.type(await screen.findByLabelText(/E-mail/), 'maria.silva@exemplo.com');
  await user.type(screen.getByLabelText(/^Senha/), 'segredo');
  await user.click(screen.getByRole('button', { name: 'Entrar' }));
}

describe('login, rotas protegidas e navegação', () => {
  it('leva ao login sem sessão e volta à página pedida depois de entrar', async () => {
    const user = userEvent.setup();
    const { router } = renderApp('/financeiro');
    expect(await screen.findByRole('heading', { name: 'Entrar' })).toBeInTheDocument();
    await login(user);
    expect(
      await screen.findByRole('heading', { name: 'Financeiro', level: 1 }),
    ).toBeInTheDocument();
    expect(router.state.location.pathname).toBe('/financeiro');
  });

  it('valida os campos antes de enviar', async () => {
    const user = userEvent.setup();
    renderApp('/veiculos');
    await user.click(await screen.findByRole('button', { name: 'Entrar' }));
    expect(screen.getByText('Informe um e-mail válido.')).toBeInTheDocument();
    expect(screen.getByText('Informe a senha.')).toBeInTheDocument();
  });

  it('navega entre os três painéis, sem Dashboard, e sai', async () => {
    const user = userEvent.setup();
    const { router } = renderApp('/');
    await login(user);
    const nav = await screen.findByRole('navigation', { name: 'Painéis' });
    const links = within(nav)
      .getAllByRole('link')
      .map((l) => l.textContent);
    expect(links).toEqual(['Veículos', 'Financeiro', 'Comparador']);
    expect(await screen.findByRole('heading', { name: 'Veículos', level: 1 })).toBeInTheDocument();

    await user.click(within(nav).getByRole('link', { name: 'Comparador' }));
    expect(screen.getByRole('heading', { name: 'Comparador', level: 1 })).toBeInTheDocument();
    expect(within(nav).getByRole('link', { name: 'Comparador' })).toHaveClass('is-active');

    await user.click(within(nav).getByRole('link', { name: 'Financeiro' }));
    expect(screen.getByRole('heading', { name: 'Financeiro', level: 1 })).toBeInTheDocument();

    await user.click(screen.getAllByRole('button', { name: 'Sair' })[0]);
    expect(await screen.findByRole('heading', { name: 'Entrar' })).toBeInTheDocument();
    expect(router.state.location.pathname).toBe('/login');
  });

  it('mantém a sessão ao recarregar e abre os modais do painel', async () => {
    const user = userEvent.setup();
    const first = renderApp('/veiculos');
    await login(user);
    await screen.findByRole('heading', { name: 'Veículos', level: 1 });

    // Simula recarregar a página: um app novo, com o mesmo token salvo.
    first.unmount();
    renderApp('/veiculos');
    expect(await screen.findByRole('heading', { name: 'Veículos', level: 1 })).toBeInTheDocument();

    await user.click(screen.getAllByRole('button', { name: 'Novo veículo' })[0]);
    expect(screen.getByRole('dialog', { name: 'Novo veículo' })).toBeInTheDocument();
  });
});
