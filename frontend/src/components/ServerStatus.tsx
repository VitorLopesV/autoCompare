import { useQuery } from '@tanstack/react-query';
import { api } from '../lib/api';
import { Button } from './Button';
import { Icon } from './Icon';

type Health = { status: string; banco: string };

export type ServerState = 'checking' | 'online' | 'db-offline' | 'offline';

/**
 * Pergunta ao back-end se ele está no ar. O back-end roda no computador de quem usa o
 * AutoCompare; se ele estiver desligado, o site avisa em vez de mostrar erros soltos.
 */
export function useServerStatus() {
  const query = useQuery({
    queryKey: ['health'],
    queryFn: () => api.get<Health>('/health'),
    refetchInterval: 30_000,
    refetchOnWindowFocus: true,
    retry: false,
    meta: { silent: true },
  });
  let state: ServerState = 'checking';
  if (query.isSuccess) state = 'online';
  else if (query.isError)
    state =
      query.error && 'status' in query.error && query.error.status === 503
        ? 'db-offline'
        : 'offline';
  return { state, retry: () => void query.refetch(), retrying: query.isFetching };
}

const text: Record<ServerState, { title: string; detail: string }> = {
  checking: { title: 'Conectando ao servidor…', detail: '' },
  online: { title: 'Servidor conectado', detail: 'Rodando no seu computador.' },
  'db-offline': {
    title: 'Banco de dados desligado',
    detail: 'O servidor está no ar, mas o PostgreSQL não respondeu.',
  },
  offline: {
    title: 'Servidor desligado',
    detail: 'Ligue o back-end no seu computador para usar o AutoCompare.',
  },
};

/** Cartão na barra lateral com o estado do servidor. */
export function ServerStatusCard({ state }: { state: ServerState }) {
  const t = text[state];
  const color =
    state === 'online'
      ? 'var(--income)'
      : state === 'checking'
        ? 'var(--ink-subtle)'
        : 'var(--expense)';
  return (
    <div className={`server-card server-${state}`} role="status">
      <div className="server-card-top">
        <span className="dot" style={{ background: color }} aria-hidden="true" />
        <span className="t-cap" style={{ color: 'var(--ink)' }}>
          {t.title}
        </span>
      </div>
      {t.detail && (
        <p className="t-cap muted" style={{ fontWeight: 400 }}>
          {t.detail}
        </p>
      )}
    </div>
  );
}

/** Faixa no topo do painel quando o servidor ou o banco estão fora do ar. */
export function ServerOfflineBanner({
  state,
  onRetry,
  retrying,
}: {
  state: ServerState;
  onRetry: () => void;
  retrying: boolean;
}) {
  if (state !== 'offline' && state !== 'db-offline') return null;
  const t = text[state];
  return (
    <div className="alert al-err server-banner" role="alert">
      <Icon name="alertCircle" />
      <div className="server-banner-text">
        <p className="t-strong" style={{ fontSize: 13 }}>
          {t.title}
        </p>
        <p>
          {state === 'offline' ? (
            <>
              Abra um terminal na pasta <code>backend</code> e rode{' '}
              <code>.\mvnw spring-boot:run</code>.
            </>
          ) : (
            t.detail + ' Confira se o serviço do PostgreSQL está rodando.'
          )}
        </p>
      </div>
      <Button size="sm" icon="refresh" onClick={onRetry} loading={retrying} loadingText="Testando…">
        Tentar de novo
      </Button>
    </div>
  );
}
