import { describe, expect, it } from 'vitest';
import {
  formatCurrency,
  formatCurrencyShort,
  formatDate,
  formatDateTime,
  formatKm,
  formatMonthRef,
  formatNumber,
  formatPercent,
} from './format';

describe('formatação', () => {
  it('formata moeda em reais', () => {
    expect(formatCurrency(129500)).toBe('R$ 129.500,00');
    expect(formatCurrency(2689.4)).toBe('R$ 2.689,40');
    expect(formatCurrency(129500, { cents: false })).toBe('R$ 129.500');
    expect(formatCurrencyShort(130000)).toBe('R$ 130 mil');
    expect(formatCurrencyShort(96500)).toBe('R$ 96,5 mil');
  });

  it('formata números, quilometragem e porcentagem', () => {
    expect(formatNumber(48200)).toBe('48.200');
    expect(formatNumber(3.456, 2)).toBe('3,46');
    expect(formatKm(39500)).toBe('39.500 km');
    expect(formatPercent(4.2)).toBe('4,2%');
    expect(formatPercent(-2.5)).toBe('−2,5%');
    expect(formatPercent(2.5, 1, { sign: true })).toBe('+2,5%');
  });

  it('formata datas no fuso de São Paulo, sem voltar um dia em datas sem hora', () => {
    expect(formatDate('2026-11-27')).toBe('27/11/2026');
    expect(formatDateTime('2026-11-27T17:32:00Z')).toBe('27/11/2026, 14:32');
    expect(formatMonthRef('2026-11')).toBe('nov/2026');
  });

  it('devolve null quando o valor falta, para a tela mostrar "Não informado"', () => {
    expect(formatCurrency(null)).toBeNull();
    expect(formatCurrency(undefined)).toBeNull();
    expect(formatCurrency(Number.NaN)).toBeNull();
    expect(formatKm(null)).toBeNull();
    expect(formatPercent(undefined)).toBeNull();
    expect(formatDate('')).toBeNull();
    expect(formatDate('não é data')).toBeNull();
  });

  it('zero é um valor, não "Não informado"', () => {
    expect(formatCurrency(0)).toBe('R$ 0,00');
    expect(formatKm(0)).toBe('0 km');
  });
});
