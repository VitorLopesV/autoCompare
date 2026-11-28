import type { UseQueryResult } from '@tanstack/react-query';
import type { ReactNode } from 'react';
import { errorMessage } from '../lib/api';
import { ErrorState, ListSkeleton } from './Feedback';

/**
 * Tratamento padrão de uma consulta: esqueleto enquanto carrega, erro com "Tentar novamente"
 * e estado vazio quando não há dados. Só chama `children` com dados prontos.
 */
export function QueryState<T>({
  query,
  children,
  loading,
  empty,
  isEmpty = (d) => Array.isArray(d) && d.length === 0,
  errorTitle,
}: {
  query: UseQueryResult<T>;
  children: (data: T) => ReactNode;
  loading?: ReactNode;
  empty?: ReactNode;
  isEmpty?: (data: T) => boolean;
  errorTitle?: ReactNode;
}) {
  if (query.isPending) return <>{loading ?? <ListSkeleton />}</>;
  if (query.isError) {
    return (
      <ErrorState
        title={errorTitle}
        message={errorMessage(query.error)}
        onRetry={() => void query.refetch()}
        retrying={query.isFetching}
      />
    );
  }
  if (empty && isEmpty(query.data)) return <>{empty}</>;
  return <>{children(query.data)}</>;
}
