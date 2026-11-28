import type { ReactNode } from 'react';
import { Icon, type IconName } from './Icon';

export type BadgeTone =
  'green' | 'amber' | 'slate' | 'rose' | 'blue' | 'indigo' | 'brand' | 'outline' | 'dashed';

export function Badge({
  tone = 'slate',
  icon,
  dot,
  children,
}: {
  tone?: BadgeTone;
  icon?: IconName;
  dot?: boolean;
  children: ReactNode;
}) {
  return (
    <span className={`badge b-${tone}`}>
      {dot && <span className="dot" aria-hidden="true" />}
      {icon && <Icon name={icon} size="xs" />}
      {children}
    </span>
  );
}

/** Estados de um veículo, com a cor de cada um no design. */
export const VEHICLE_STATES = {
  DISPONIVEL: { label: 'Disponível', tone: 'green', color: 'var(--income)' },
  EM_NEGOCIACAO: { label: 'Em negociação', tone: 'amber', color: 'var(--warning)' },
  VENDIDO_INDISPONIVEL: { label: 'Vendido/Indisponível', tone: 'slate', color: 'var(--cat-5)' },
  DESCARTADO: { label: 'Descartado', tone: 'rose', color: 'var(--expense)' },
} as const satisfies Record<string, { label: string; tone: BadgeTone; color: string }>;

export type VehicleState = keyof typeof VEHICLE_STATES;

export function VehicleStateBadge({ state }: { state: VehicleState }) {
  const s = VEHICLE_STATES[state];
  return (
    <Badge tone={s.tone} dot>
      {s.label}
    </Badge>
  );
}

/**
 * Posição do anúncio em relação à FIPE. `diffPercent` positivo = acima da FIPE (pior para quem compra).
 */
export function FipeBadge({
  diffPercent,
  label,
}: {
  diffPercent: number | null | undefined;
  label?: string;
}) {
  if (diffPercent === null || diffPercent === undefined) {
    return <Badge tone="dashed">FIPE indisponível</Badge>;
  }
  const abs = new Intl.NumberFormat('pt-BR', {
    minimumFractionDigits: 1,
    maximumFractionDigits: 1,
  }).format(Math.abs(diffPercent));
  if (Math.abs(diffPercent) < 0.05) {
    return (
      <Badge tone="slate" icon="equal">
        {label ?? 'Igual à FIPE'}
      </Badge>
    );
  }
  return diffPercent > 0 ? (
    <Badge tone="rose" icon="arrowUp">
      {label ?? `${abs}% acima da FIPE`}
    </Badge>
  ) : (
    <Badge tone="green" icon="arrowDown">
      {label ?? `${abs}% abaixo da FIPE`}
    </Badge>
  );
}
