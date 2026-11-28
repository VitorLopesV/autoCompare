import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { formatCurrency } from '../lib/format';
import { FipeBadge, VehicleStateBadge } from './Badge';
import { CalculatedValue, NotInformed, OriginTag, SourceHint, Value } from './Values';

const brl = (v: number) => formatCurrency(v);

describe('valores', () => {
  it('mostra "Não informado" quando o valor falta', () => {
    render(<Value value={null} format={brl} />);
    expect(screen.getByText('Não informado')).toHaveClass('na');
  });

  it('mostra zero como valor e não como "Não informado"', () => {
    render(<Value value={0} format={brl} />);
    expect(screen.getByText('R$ 0,00')).toBeInTheDocument();
    expect(screen.queryByText('Não informado')).not.toBeInTheDocument();
  });

  it('aceita um texto alternativo para "Não informado"', () => {
    render(<NotInformed>Taxa: Não informado</NotInformed>);
    expect(screen.getByText('Taxa: Não informado')).toBeInTheDocument();
  });

  it('diferencia valor calculado do informado com o selo ƒx', () => {
    render(
      <>
        <Value value={2689.4} format={brl} />
        <CalculatedValue value={2623.45} format={brl} />
      </>,
    );
    expect(screen.getAllByRole('img', { name: 'Valor calculado' })).toHaveLength(1);
    expect(screen.getByText('R$ 2.623,45').closest('.calc-val')).not.toBeNull();
    expect(screen.getByText('R$ 2.689,40').closest('.calc-val')).toBeNull();
  });

  it('valor calculado ausente continua "Não informado", sem selo', () => {
    render(<CalculatedValue value={undefined} format={brl} />);
    expect(screen.getByText('Não informado')).toBeInTheDocument();
    expect(screen.queryByRole('img', { name: 'Valor calculado' })).not.toBeInTheDocument();
  });

  it('diferencia alteração manual de bot', () => {
    render(
      <>
        <OriginTag origin="manual" />
        <OriginTag origin="bot" />
      </>,
    );
    expect(screen.getByText('manual')).toHaveClass('tag-manual');
    expect(screen.getByText('bot')).toHaveClass('tag-bot');
  });

  it('diferencia dado digitado pelo usuário de dado obtido do anúncio', () => {
    render(
      <>
        <SourceHint source="user" />
        <SourceHint source="auto" />
      </>,
    );
    expect(screen.getByText('por você')).toHaveClass('src-user');
    expect(screen.getByText('do anúncio')).toHaveClass('src-auto');
  });

  it('mostra estado do veículo e posição em relação à FIPE', () => {
    render(
      <>
        <VehicleStateBadge state="EM_NEGOCIACAO" />
        <FipeBadge diffPercent={-4.2} />
        <FipeBadge diffPercent={2.5} />
        <FipeBadge diffPercent={0} />
        <FipeBadge diffPercent={null} />
      </>,
    );
    expect(screen.getByText('Em negociação')).toHaveClass('b-amber');
    expect(screen.getByText('4,2% abaixo da FIPE')).toHaveClass('b-green');
    expect(screen.getByText('2,5% acima da FIPE')).toHaveClass('b-rose');
    expect(screen.getByText('Igual à FIPE')).toBeInTheDocument();
    expect(screen.getByText('FIPE indisponível')).toBeInTheDocument();
  });
});
