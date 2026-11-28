/**
 * Formatação padrão do AutoCompare (pt-BR).
 *
 * Toda função recebe `null`/`undefined` e devolve `null` nesses casos, para que a tela
 * mostre o componente <NotInformed /> em vez de um zero ou de um traço improvisado.
 */

export type Maybe<T> = T | null | undefined;

const LOCALE = 'pt-BR';
const TIME_ZONE = 'America/Sao_Paulo';

const isMissing = (v: unknown): v is null | undefined =>
  v === null || v === undefined || (typeof v === 'number' && Number.isNaN(v));

const brl = new Intl.NumberFormat(LOCALE, { style: 'currency', currency: 'BRL' });
const brlInt = new Intl.NumberFormat(LOCALE, {
  style: 'currency',
  currency: 'BRL',
  maximumFractionDigits: 0,
});

/** R$ 129.500,00, ou R$ 129.500 com `{ cents: false }`. */
export function formatCurrency(
  value: Maybe<number>,
  opts: { cents?: boolean } = {},
): string | null {
  if (isMissing(value)) return null;
  // Intl usa espaço não separável entre "R$" e o número; normalizamos para espaço comum.
  return (opts.cents === false ? brlInt : brl).format(value).replace(/\s/g, ' ');
}

/** Valor em "mil": R$ 130 mil. Usado em filtros e resumos. */
export function formatCurrencyShort(value: Maybe<number>): string | null {
  if (isMissing(value)) return null;
  if (Math.abs(value) >= 1000) {
    const mil = new Intl.NumberFormat(LOCALE, { maximumFractionDigits: 1 }).format(value / 1000);
    return `R$ ${mil} mil`;
  }
  return formatCurrency(value, { cents: false });
}

/** 48.200 · 3,5 (com casas decimais opcionais). */
export function formatNumber(value: Maybe<number>, decimals = 0): string | null {
  if (isMissing(value)) return null;
  return new Intl.NumberFormat(LOCALE, {
    minimumFractionDigits: decimals,
    maximumFractionDigits: decimals,
  }).format(value);
}

/** 48.200 km */
export function formatKm(value: Maybe<number>): string | null {
  const n = formatNumber(value);
  return n === null ? null : `${n} km`;
}

/** 4,2% — o valor já vem em pontos percentuais (4.2 → "4,2%"). */
export function formatPercent(
  value: Maybe<number>,
  decimals = 1,
  opts: { sign?: boolean } = {},
): string | null {
  if (isMissing(value)) return null;
  const n = formatNumber(Math.abs(value), decimals)!;
  const sign = opts.sign ? (value > 0 ? '+' : value < 0 ? '−' : '') : value < 0 ? '−' : '';
  return `${sign}${n}%`;
}

type DateInput = Maybe<string | number | Date>;

function toDate(value: DateInput): Date | null {
  if (isMissing(value) || value === '') return null;
  // "2026-11-27" (só data) é interpretado como data local, não UTC, para não voltar um dia.
  if (typeof value === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(value)) {
    const [y, m, d] = value.split('-').map(Number);
    return new Date(y, m - 1, d, 12);
  }
  const d = value instanceof Date ? value : new Date(value);
  return Number.isNaN(d.getTime()) ? null : d;
}

/** 27/11/2026 */
export function formatDate(value: DateInput): string | null {
  const d = toDate(value);
  if (!d) return null;
  return new Intl.DateTimeFormat(LOCALE, {
    timeZone: TIME_ZONE,
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
  }).format(d);
}

/** 27/11/2026, 14:32 */
export function formatDateTime(value: DateInput): string | null {
  const d = toDate(value);
  if (!d) return null;
  return new Intl.DateTimeFormat(LOCALE, {
    timeZone: TIME_ZONE,
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  }).format(d);
}

/** 14:32 */
export function formatTime(value: DateInput): string | null {
  const d = toDate(value);
  if (!d) return null;
  return new Intl.DateTimeFormat(LOCALE, {
    timeZone: TIME_ZONE,
    hour: '2-digit',
    minute: '2-digit',
  }).format(d);
}

const MONTHS = ['jan', 'fev', 'mar', 'abr', 'mai', 'jun', 'jul', 'ago', 'set', 'out', 'nov', 'dez'];

/** Mês de referência da FIPE: "2026-11" ou uma data → "nov/2026". */
export function formatMonthRef(value: DateInput): string | null {
  if (typeof value === 'string' && /^\d{4}-\d{2}$/.test(value)) {
    const [y, m] = value.split('-').map(Number);
    return `${MONTHS[m - 1]}/${y}`;
  }
  const d = toDate(value);
  if (!d) return null;
  return `${MONTHS[d.getMonth()]}/${d.getFullYear()}`;
}
