package br.com.autocompare.financeiro.comparacao;

import java.math.BigDecimal;

/** Um indicador com a origem do valor. Indicador não informado é {@code null} ("Não informado"). */
public record Valor(BigDecimal valor, OrigemValor origem) {

  static Valor informado(BigDecimal v) {
    return v == null ? null : new Valor(v, OrigemValor.INFORMADO);
  }

  static Valor informado(Integer v) {
    return v == null ? null : new Valor(BigDecimal.valueOf(v), OrigemValor.INFORMADO);
  }

  static Valor calculado(BigDecimal v) {
    return v == null ? null : new Valor(v, OrigemValor.CALCULADO);
  }
}
