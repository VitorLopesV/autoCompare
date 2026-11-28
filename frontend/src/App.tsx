import { QueryClientProvider, type QueryClient } from '@tanstack/react-query';
import { useState, type ReactNode } from 'react';
import { createBrowserRouter, Navigate, RouterProvider, type RouteObject } from 'react-router-dom';
import { Toaster } from './components/Toaster';
import { AppLayout } from './layout/AppLayout';
import { createQueryClient } from './lib/queryClient';
import { ComparadorPage } from './pages/ComparadorPage';
import { FinanceiroPage } from './pages/FinanceiroPage';
import { VeiculosPage } from './pages/VeiculosPage';

/** O app abre direto nos painéis: não há login. */
export const routes: RouteObject[] = [
  {
    element: <AppLayout />,
    children: [
      { index: true, element: <Navigate to="/veiculos" replace /> },
      { path: 'veiculos', element: <VeiculosPage /> },
      { path: 'financeiro', element: <FinanceiroPage /> },
      { path: 'comparador', element: <ComparadorPage /> },
      { path: '*', element: <Navigate to="/veiculos" replace /> },
    ],
  },
];

/** Provedores comuns (consulta à API e avisos). Os testes usam o mesmo, com outro roteador. */
export function AppProviders({ client, children }: { client: QueryClient; children: ReactNode }) {
  return (
    <QueryClientProvider client={client}>
      {children}
      <Toaster />
    </QueryClientProvider>
  );
}

export function App() {
  const [client] = useState(createQueryClient);
  const [router] = useState(() => createBrowserRouter(routes));
  return (
    <AppProviders client={client}>
      <RouterProvider router={router} />
    </AppProviders>
  );
}
