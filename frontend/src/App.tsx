import { QueryClientProvider, type QueryClient } from '@tanstack/react-query';
import { useState, type ReactNode } from 'react';
import { createBrowserRouter, Navigate, RouterProvider, type RouteObject } from 'react-router-dom';
import { AuthProvider } from './auth/AuthContext';
import { LoginPage } from './auth/LoginPage';
import { RequireAuth } from './auth/RequireAuth';
import { Toaster } from './components/Toaster';
import { AppLayout } from './layout/AppLayout';
import { createQueryClient } from './lib/queryClient';
import { ComparadorPage } from './pages/ComparadorPage';
import { FinanceiroPage } from './pages/FinanceiroPage';
import { VeiculosPage } from './pages/VeiculosPage';

export const routes: RouteObject[] = [
  { path: '/login', element: <LoginPage /> },
  {
    element: <RequireAuth />,
    children: [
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
    ],
  },
];

/** Provedores comuns (consulta à API e sessão). Os testes usam o mesmo, com outro roteador. */
export function AppProviders({ client, children }: { client: QueryClient; children: ReactNode }) {
  return (
    <QueryClientProvider client={client}>
      <AuthProvider>
        {children}
        <Toaster />
      </AuthProvider>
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
