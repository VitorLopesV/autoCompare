package br.com.autocompare.fipe;

import br.com.autocompare.veiculo.Veiculo;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;

/**
 * Seção {@code fipe} do veículo. A diferença usa só o valor anunciado (o valor desejado por
 * negociação não entra). Sem valor FIPE, tudo vem {@code null} e a classificação é {@code
 * INDISPONIVEL}.
 */
public record FipeResposta(
    BigDecimal valor,
    String mesReferencia,
    BigDecimal diferencaValor,
    BigDecimal diferencaPercentual,
    ClassificacaoFipe classificacao,
    OffsetDateTime atualizadoEm) {

  public static FipeResposta de(Veiculo v) {
    BigDecimal fipe = v.getFipeValor();
    if (fipe == null || v.getValorAnunciado() == null) {
      return new FipeResposta(
          null, null, null, null, ClassificacaoFipe.INDISPONIVEL, v.getFipeConsultadoEm());
    }
    BigDecimal diferenca = diferencaValor(v.getValorAnunciado(), fipe);
    return new FipeResposta(
        fipe,
        v.getFipeMesReferencia(),
        diferenca,
        diferencaPercentual(v.getValorAnunciado(), fipe),
        classificar(diferenca),
        v.getFipeConsultadoEm());
  }

  /** valor anunciado − valor FIPE. */
  public static BigDecimal diferencaValor(BigDecimal anunciado, BigDecimal fipe) {
    return anunciado.subtract(fipe).setScale(2, RoundingMode.HALF_UP);
  }

  /** ((valor anunciado − valor FIPE) / valor FIPE) × 100, em 2 casas. */
  public static BigDecimal diferencaPercentual(BigDecimal anunciado, BigDecimal fipe) {
    return anunciado
        .subtract(fipe)
        .multiply(BigDecimal.valueOf(100))
        .divide(fipe, 2, RoundingMode.HALF_UP);
  }

  public static ClassificacaoFipe classificar(BigDecimal diferencaValor) {
    int sinal = diferencaValor.signum();
    return sinal > 0
        ? ClassificacaoFipe.ACIMA
        : sinal < 0 ? ClassificacaoFipe.ABAIXO : ClassificacaoFipe.IGUAL;
  }
}
