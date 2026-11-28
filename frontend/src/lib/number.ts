/**
 * Leitura de números digitados em pt-BR.
 *
 * Aceita "129.500,50", "129500,50" e "129500.50". Devolve `null` para texto vazio ou inválido,
 * nunca zero: dado ausente continua ausente.
 */
export function parseDecimal(text: string | null | undefined): number | null {
  if (text === null || text === undefined) return null;
  let t = text.trim().replace(/\s/g, '').replace(/^R\$/i, '');
  if (t === '') return null;
  if (t.includes(',')) {
    // vírgula é o decimal; pontos são separadores de milhar
    t = t.replace(/\./g, '').replace(',', '.');
  } else if ((t.match(/\./g) ?? []).length > 1) {
    t = t.replace(/\./g, '');
  } else if (/^\d{1,3}\.\d{3}$/.test(t)) {
    // "129.500" (um ponto seguido de 3 dígitos) é milhar, não decimal
    t = t.replace('.', '');
  }
  if (!/^-?\d+(\.\d+)?$/.test(t)) return null;
  const n = Number(t);
  return Number.isFinite(n) ? n : null;
}

/** Inteiro sem sinal ("48.200" ou "48200"); `null` se vazio ou com decimais. */
export function parseInteger(text: string | null | undefined): number | null {
  const n = parseDecimal(text);
  return n !== null && Number.isInteger(n) ? n : null;
}

/** Número para preencher um campo de texto (sem separador de milhar): 129500.5 → "129500,5". */
export function toInputText(value: number | null | undefined): string {
  if (value === null || value === undefined) return '';
  return String(value).replace('.', ',');
}
