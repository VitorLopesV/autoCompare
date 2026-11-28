import type { CSSProperties, ReactNode } from 'react';
import { Button } from './Button';
import { Icon, type IconName } from './Icon';

type AlertTone = 'info' | 'ok' | 'warn' | 'err' | 'calc';

const alertIcons: Record<AlertTone, IconName> = {
  info: 'info',
  ok: 'checkCircle',
  warn: 'alertTriangle',
  err: 'alertCircle',
  calc: 'calculator',
};

/** Aviso dentro de uma tela ou modal. */
export function Alert({
  tone = 'info',
  icon,
  children,
}: {
  tone?: AlertTone;
  icon?: IconName;
  children: ReactNode;
}) {
  return (
    <div className={`alert al-${tone}`} role={tone === 'err' ? 'alert' : 'status'}>
      <Icon name={icon ?? alertIcons[tone]} />
      <div>{children}</div>
    </div>
  );
}

type EmptyTone = 'brand' | 'slate' | 'indigo' | 'rose' | 'blue' | 'amber';

/** Estado vazio: sempre diz o próximo passo e oferece uma ação. */
export function EmptyState({
  icon,
  tone = 'slate',
  title,
  children,
  actions,
  hero,
}: {
  icon: IconName;
  tone?: EmptyTone;
  title: ReactNode;
  children?: ReactNode;
  actions?: ReactNode;
  /** Versão grande, para um painel inteiro sem dados. */
  hero?: boolean;
}) {
  return (
    <div className={`card empty${hero ? ' empty-hero' : ''}${tone === 'rose' ? ' empty-err' : ''}`}>
      {hero ? (
        <span className="ring empty-ring">
          <Icon name={icon} style={{ width: 32, height: 32 }} />
        </span>
      ) : (
        <span className={`kpi-ic empty-ic${tone === 'brand' ? '' : ` ic-${tone}`}`}>
          <Icon name={icon} />
        </span>
      )}
      <div className="empty-text">
        <h3 className="t-card">{title}</h3>
        {children && <p className="muted">{children}</p>}
      </div>
      {actions && <div className="empty-actions">{actions}</div>}
    </div>
  );
}

/** Erro ao carregar: diz o que houve, o que foi preservado e como seguir. */
export function ErrorState({
  title = 'Não foi possível carregar os dados',
  message = 'Seus cadastros estão seguros. Verifique a conexão e tente de novo.',
  onRetry,
  retrying,
}: {
  title?: ReactNode;
  message?: ReactNode;
  onRetry?: () => void;
  retrying?: boolean;
}) {
  return (
    <div role="alert">
      <EmptyState
        icon="alertCircle"
        tone="rose"
        title={title}
        actions={
          onRetry && (
            <Button
              size="sm"
              icon="refresh"
              onClick={onRetry}
              loading={retrying}
              loadingText="Tentando…"
            >
              Tentar novamente
            </Button>
          )
        }
      >
        {message}
      </EmptyState>
    </div>
  );
}

/** Bloco de esqueleto com brilho, na forma do conteúdo final. */
export function Skeleton({
  width,
  height = 12,
  radius,
  style,
  delay,
}: {
  width?: CSSProperties['width'];
  height?: CSSProperties['height'];
  radius?: CSSProperties['borderRadius'];
  style?: CSSProperties;
  delay?: number;
}) {
  return (
    <span
      className="sk"
      aria-hidden="true"
      style={{
        width,
        height,
        borderRadius: radius,
        animationDelay: delay ? `${delay}s` : undefined,
        ...style,
      }}
    />
  );
}

/** Esqueleto padrão de uma lista enquanto os dados carregam. */
export function ListSkeleton({
  rows = 3,
  label = 'Carregando…',
}: {
  rows?: number;
  label?: string;
}) {
  return (
    <div className="card sk-list" aria-busy="true" role="status" aria-label={label}>
      {Array.from({ length: rows }, (_, i) => (
        <div className="sk-row" key={i}>
          <Skeleton width={56} height={40} radius={8} delay={i * 0.1} />
          <Skeleton height={12} style={{ flex: 1 }} delay={i * 0.1} />
          <Skeleton width={70} height={12} delay={i * 0.1} />
          <Skeleton width={90} height={24} radius={999} delay={i * 0.1} />
        </div>
      ))}
    </div>
  );
}

/** Barra de progresso indeterminada (importação, consulta FIPE). */
export function ScanBar({ label = 'Carregando' }: { label?: string }) {
  return <div className="scanbar" role="progressbar" aria-label={label} />;
}
