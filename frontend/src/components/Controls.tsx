import type { ReactNode } from 'react';
import { Icon, type IconName } from './Icon';

type Option<T extends string> = { value: T; label: ReactNode; icon?: IconName; count?: number };

/** Controle segmentado (cards/tabela, todas/manual/bot...). */
export function Segmented<T extends string>({
  options,
  value,
  onChange,
  label,
  full,
}: {
  options: Option<T>[];
  value: T;
  onChange: (v: T) => void;
  label: string;
  full?: boolean;
}) {
  return (
    <div className={`seg${full ? ' seg-full' : ''}`} role="group" aria-label={label}>
      {options.map((o) => (
        <button
          key={o.value}
          type="button"
          className={`seg-btn${o.value === value ? ' is-on' : ''}`}
          aria-pressed={o.value === value}
          onClick={() => onChange(o.value)}
        >
          {o.icon && <Icon name={o.icon} size={full ? 'xs' : 'sm'} />}
          {o.label}
        </button>
      ))}
    </div>
  );
}

/** Abas de conteúdo. */
export function Tabs<T extends string>({
  options,
  value,
  onChange,
  label,
}: {
  options: Option<T>[];
  value: T;
  onChange: (v: T) => void;
  label: string;
}) {
  return (
    <div className="tabs" role="tablist" aria-label={label}>
      {options.map((o) => (
        <button
          key={o.value}
          type="button"
          role="tab"
          className={`tab${o.value === value ? ' is-on' : ''}`}
          aria-selected={o.value === value}
          onClick={() => onChange(o.value)}
        >
          {o.icon && <Icon name={o.icon} size="sm" />}
          {o.label}
          {o.count !== undefined && <span className="count num">{o.count}</span>}
        </button>
      ))}
    </div>
  );
}

/** Chip de filtro removível, ou de alternância (`pressed`). */
export function Chip({
  children,
  onRemove,
  pressed,
  onClick,
  dotColor,
  count,
  hidden,
}: {
  children: ReactNode;
  onRemove?: () => void;
  pressed?: boolean;
  onClick?: () => void;
  dotColor?: string;
  count?: number;
  /** Categoria oculta (fica tracejada). */
  hidden?: boolean;
}) {
  const cls = `chip${onClick ? ' chip-state' : ''}${pressed ? ' is-on' : ''}${hidden ? ' is-hidden' : ''}`;
  const content = (
    <>
      {dotColor && <span className="dot" style={{ background: dotColor }} aria-hidden="true" />}
      {children}
      {count !== undefined && <span className="num chip-n">{count}</span>}
    </>
  );
  if (onClick) {
    return (
      <button type="button" className={cls} aria-pressed={pressed} onClick={onClick}>
        {content}
      </button>
    );
  }
  return (
    <span className={cls}>
      {content}
      {onRemove && (
        <button
          type="button"
          className="x"
          onClick={onRemove}
          aria-label={`Remover ${typeof children === 'string' ? children : 'filtro'}`}
        >
          <Icon name="x" size="xs" />
        </button>
      )}
    </span>
  );
}
