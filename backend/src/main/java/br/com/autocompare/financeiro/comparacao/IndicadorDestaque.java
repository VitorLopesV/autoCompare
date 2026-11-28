package br.com.autocompare.financeiro.comparacao;

import java.util.function.Function;

/** Indicadores em que o menor valor é destacado. Não existe vencedor geral. */
public enum IndicadorDestaque {
  MENOR_PARCELA(ItemComparacao::valorParcela),
  MENOR_ENTRADA(ItemComparacao::valorEntrada),
  MENOR_DESEMBOLSO_TOTAL(ItemComparacao::totalDesembolsado),
  MENOR_JUROS(ItemComparacao::totalJuros),
  MENOR_PRAZO(ItemComparacao::quantidadeParcelas);

  private final Function<ItemComparacao, Valor> campo;

  IndicadorDestaque(Function<ItemComparacao, Valor> campo) {
    this.campo = campo;
  }

  Valor de(ItemComparacao item) {
    return campo.apply(item);
  }
}
