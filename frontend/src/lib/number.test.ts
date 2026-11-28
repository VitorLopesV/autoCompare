import { describe, expect, it } from 'vitest';
import { parseDecimal, parseInteger, toInputText } from './number';

describe('parseDecimal', () => {
  it('lê números em pt-BR e em formato simples', () => {
    expect(parseDecimal('129.500,50')).toBe(129500.5);
    expect(parseDecimal('129500,5')).toBe(129500.5);
    expect(parseDecimal('129500.5')).toBe(129500.5);
    expect(parseDecimal('R$ 1.234.567,89')).toBe(1234567.89);
    expect(parseDecimal('48.200')).toBe(48200);
    expect(parseDecimal('1,49')).toBe(1.49);
    expect(parseDecimal('0')).toBe(0);
  });

  it('texto vazio ou inválido vira null, nunca zero', () => {
    expect(parseDecimal('')).toBeNull();
    expect(parseDecimal('   ')).toBeNull();
    expect(parseDecimal('abc')).toBeNull();
    expect(parseDecimal('12,3,4')).toBeNull();
    expect(parseDecimal(null)).toBeNull();
    expect(parseDecimal(undefined)).toBeNull();
  });
});

describe('parseInteger / toInputText', () => {
  it('só aceita inteiros', () => {
    expect(parseInteger('48.200')).toBe(48200);
    expect(parseInteger('2020')).toBe(2020);
    expect(parseInteger('10,5')).toBeNull();
    expect(parseInteger('')).toBeNull();
  });

  it('formata para o campo de texto', () => {
    expect(toInputText(129500.5)).toBe('129500,5');
    expect(toInputText(2020)).toBe('2020');
    expect(toInputText(null)).toBe('');
  });
});
