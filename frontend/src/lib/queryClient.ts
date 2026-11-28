import { MutationCache, QueryCache, QueryClient } from '@tanstack/react-query';
import { ApiError, errorMessage } from './api';
import { notify } from './toast';

/**
 * Regras padrão de carregamento e erro:
 * - consultas tentam de novo uma vez, exceto em erros do cliente (4xx), que não mudam ao repetir;
 * - erro numa consulta que já tinha dados (atualização em segundo plano) vira aviso;
 *   sem dados, a própria tela mostra <QueryState> com "Tentar novamente";
 * - erro numa mutação vira aviso, salvo se a mutação tratar o erro (`meta: { silent: true }`).
 */
export function createQueryClient() {
  const client: QueryClient = new QueryClient({
    queryCache: new QueryCache({
      onError: (error, query) => {
        if (error instanceof ApiError && error.isUnauthorized) return;
        if (query.state.data !== undefined)
          notify.error('Não foi possível atualizar', errorMessage(error));
      },
    }),
    mutationCache: new MutationCache({
      onError: (error, _vars, _ctx, mutation) => {
        if (mutation.meta?.silent) return;
        if (error instanceof ApiError && error.isUnauthorized) return;
        notify.error('Não foi possível salvar', errorMessage(error));
      },
    }),
    defaultOptions: {
      queries: {
        staleTime: 30_000,
        refetchOnWindowFocus: false,
        retry: (failureCount, error) => {
          if (error instanceof ApiError && error.status >= 400 && error.status < 500) return false;
          return failureCount < 1;
        },
      },
      mutations: { retry: false },
    },
  });
  return client;
}

declare module '@tanstack/react-query' {
  interface Register {
    mutationMeta: { silent?: boolean };
  }
}
