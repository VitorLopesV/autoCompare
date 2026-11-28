/** Página devolvida pela API: `{ itens, pagina, tamanho, total }`. */
export type Pagina<T> = { itens: T[]; pagina: number; tamanho: number; total: number };

/** Monta `?a=1&b=2` ignorando valores vazios; listas repetem o parâmetro (`estado=A&estado=B`). */
export function toQuery(params: Record<string, string | number | string[] | null | undefined>) {
  const q = new URLSearchParams();
  for (const [key, value] of Object.entries(params)) {
    if (value === null || value === undefined || value === '') continue;
    if (Array.isArray(value)) value.forEach((v) => v !== '' && q.append(key, v));
    else q.set(key, String(value));
  }
  const text = q.toString();
  return text ? `?${text}` : '';
}

/** Pedaço de um erro 400/422 da API: `{ message, fields: { campo: "mensagem" } }`. */
export function fieldErrors(details: unknown): Record<string, string> {
  if (details && typeof details === 'object' && 'fields' in details) {
    const fields = (details as { fields?: unknown }).fields;
    if (fields && typeof fields === 'object') return fields as Record<string, string>;
  }
  return {};
}
