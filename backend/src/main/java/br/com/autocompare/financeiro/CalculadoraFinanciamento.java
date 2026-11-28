package br.com.autocompare.financeiro;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * Cálculos de financiamento (Tabela Price), sem dependência do Spring. Regras em docs/DECISOES.md:
 * contas intermediárias em {@link MathContext#DECIMAL128}; só o resultado final é arredondado, em 2
 * casas, {@code HALF_UP}; o valor da parcela é arredondado primeiro e os totais saem dele.
 */
public final class CalculadoraFinanciamento {

  private static final MathContext MC = MathContext.DECIMAL128;
  private static final BigDecimal CEM = BigDecimal.valueOf(100);

  private CalculadoraFinanciamento() {}

  /**
   * Resultados calculados pelo sistema. Na simulação todos vêm preenchidos. Na proposta recebida,
   * {@code valorFinanciado} e {@code valorParcela} são os informados pelo usuário e aparecem fora
   * deste objeto (aqui ficam {@code null}); só os derivados são calculados.
   */
  public record Calculado(
      BigDecimal valorFinanciado,
      BigDecimal valorParcela,
      BigDecimal totalParcelas,
      BigDecimal totalDesembolsado,
      BigDecimal totalJuros) {}

  /** Simulação própria: valor financiado, parcela (Price) e totais. */
  public static Calculado simular(
      BigDecimal valorVeiculo, BigDecimal entrada, BigDecimal taxaMensalPercentual, int parcelas) {
    BigDecimal financiado = dinheiro(valorVeiculo.subtract(entrada));
    BigDecimal parcela = parcelaPrice(financiado, taxaMensalPercentual, parcelas);
    Calculado derivados = derivar(entrada, financiado, parcela, parcelas);
    return new Calculado(
        financiado,
        parcela,
        derivados.totalParcelas(),
        derivados.totalDesembolsado(),
        derivados.totalJuros());
  }

  /** {@code parcela = PV × i / (1 − (1 + i)^−n)}; com taxa zero, {@code PV ÷ n}. */
  public static BigDecimal parcelaPrice(
      BigDecimal valorFinanciado, BigDecimal taxaMensalPercentual, int parcelas) {
    BigDecimal i = taxaMensalPercentual.divide(CEM, MC);
    if (i.signum() == 0) {
      return dinheiro(valorFinanciado.divide(BigDecimal.valueOf(parcelas), MC));
    }
    BigDecimal fator = BigDecimal.ONE.add(i).pow(parcelas, MC); // (1 + i)^n
    BigDecimal parcela =
        valorFinanciado
            .multiply(i, MC)
            .multiply(fator, MC)
            .divide(fator.subtract(BigDecimal.ONE), MC);
    return dinheiro(parcela);
  }

  /** Totais derivados de valores já conhecidos (usados na proposta recebida, sem alterá-los). */
  public static Calculado derivar(
      BigDecimal entrada, BigDecimal valorFinanciado, BigDecimal valorParcela, int parcelas) {
    BigDecimal totalParcelas = dinheiro(valorParcela.multiply(BigDecimal.valueOf(parcelas)));
    return new Calculado(
        null,
        null,
        totalParcelas,
        dinheiro(totalParcelas.add(entrada)),
        dinheiro(totalParcelas.subtract(valorFinanciado)));
  }

  static BigDecimal dinheiro(BigDecimal v) {
    return v.setScale(2, RoundingMode.HALF_UP);
  }
}
