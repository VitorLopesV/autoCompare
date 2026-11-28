import type { ReactNode } from 'react';
import { Icon } from './Icon';

/**
 * "Não informado": itálico, cor sutil e ícone de traço.
 * Nunca vira zero, vantagem ou penalidade — use sempre que o dado não existir.
 */
export function NotInformed({
  children = 'Não informado',
  icon = true,
}: {
  children?: ReactNode;
  icon?: boolean;
}) {
  return (
    <span className="na">
      {icon && <Icon name="minusCircle" size="xs" />}
      {children}
    </span>
  );
}

type ValueProps<T> = {
  value: T | null | undefined;
  /** Formata o valor; se devolver null, também mostra "Não informado". */
  format?: (v: T) => string | null;
  /** Texto alternativo ao "Não informado" (ex.: "Taxa: Não informado"). */
  empty?: ReactNode;
};

/** Mostra o valor formatado ou, se ele faltar, o <NotInformed />. */
export function Value<T>({ value, format, empty }: ValueProps<T>) {
  if (value === null || value === undefined || value === '')
    return <NotInformed>{empty}</NotInformed>;
  const text = format ? format(value) : String(value);
  if (text === null) return <NotInformed>{empty}</NotInformed>;
  return <span className="num">{text}</span>;
}

/** Selo "ƒx" de valor calculado pelo sistema. */
export function CalcMark({ title = 'Valor calculado' }: { title?: string }) {
  return (
    <span className="fx" title={title} aria-label={title} role="img">
      ƒx
    </span>
  );
}

/**
 * Valor calculado pelo sistema (parcela, CET, diferença FIPE...): selo ƒx, cor de cálculo e
 * sublinhado pontilhado. Um valor informado pelo usuário é texto normal e nunca recalculado.
 */
export function CalculatedValue<T>({ mark = true, ...props }: ValueProps<T> & { mark?: boolean }) {
  if (props.value === null || props.value === undefined) return <Value {...props} />;
  return (
    <span className="calc">
      <span className="calc-val">
        <Value {...props} />
      </span>
      {mark && <CalcMark />}
    </span>
  );
}

export type ChangeOrigin = 'manual' | 'bot';

/** Origem de uma alteração no histórico: `manual` (feita pelo usuário) ou `bot` (automática). */
export function OriginTag({ origin, live = true }: { origin: ChangeOrigin; live?: boolean }) {
  if (origin === 'bot') {
    return (
      <span className="tag tag-bot" title="Alteração automática">
        {live && <span className="pulse" aria-hidden="true" />}bot
      </span>
    );
  }
  return (
    <span className="tag tag-manual" title="Alteração feita por você">
      manual
    </span>
  );
}

/** Ícone da linha do tempo para a origem da alteração. */
export function OriginIcon({ origin, warn }: { origin: ChangeOrigin; warn?: boolean }) {
  return (
    <span className={`ev-ic ${warn ? 'ev-warn' : origin === 'bot' ? 'ev-bot' : 'ev-manual'}`}>
      <Icon name={origin === 'bot' ? 'bot' : 'user'} size="sm" />
    </span>
  );
}

export type DataSource = 'user' | 'auto';

/** Indica, no rótulo de um campo, se o dado foi digitado pelo usuário ou obtido do anúncio. */
export function SourceHint({ source }: { source: DataSource }) {
  return source === 'auto' ? (
    <span className="src src-auto">
      <Icon name="sparkle" size="xs" />
      do anúncio
    </span>
  ) : (
    <span className="src src-user">
      <Icon name="user" size="xs" />
      por você
    </span>
  );
}
