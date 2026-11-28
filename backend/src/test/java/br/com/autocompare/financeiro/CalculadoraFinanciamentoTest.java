package br.com.autocompare.financeiro;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.autocompare.financeiro.CalculadoraFinanciamento.Calculado;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/**
 * Cálculos conferidos contra valores de referência da Tabela Price (calculados à parte com
 * aritmética decimal de 40 dígitos): PMT = PV·i / (1 − (1 + i)^−n).
 */
class CalculadoraFinanciamentoTest {

  private static BigDecimal d(String v) {
    return new BigDecimal(v);
  }

  @Test
  void parcelaBateComOsValoresDeReferencia() {
    // 10.000 a 1% a.m. em 12 meses = 888,49 (exemplo clássico de matemática financeira)
    assertThat(CalculadoraFinanciamento.parcelaPrice(d("10000"), d("1"), 12))
        .isEqualByComparingTo("888.49");
    // 100.000 a 2% a.m. em 24 meses = 5.287,11
    assertThat(CalculadoraFinanciamento.parcelaPrice(d("100000"), d("2"), 24))
        .isEqualByComparingTo("5287.11");
    assertThat(CalculadoraFinanciamento.parcelaPrice(d("80000"), d("1.49"), 48))
        .isEqualByComparingTo("2344.99");
    assertThat(CalculadoraFinanciamento.parcelaPrice(d("50000"), d("1.99"), 60))
        .isEqualByComparingTo("1434.92");
  }

  @Test
  void simulacaoCompletaComEntrada() {
    // Veículo 100.000, entrada 20.000 → financia 80.000 a 1,49% em 48x
    Calculado c = CalculadoraFinanciamento.simular(d("100000"), d("20000"), d("1.49"), 48);

    assertThat(c.valorFinanciado()).isEqualByComparingTo("80000.00");
    assertThat(c.valorParcela()).isEqualByComparingTo("2344.99");
    assertThat(c.totalParcelas()).isEqualByComparingTo("112559.52"); // 2344,99 × 48
    assertThat(c.totalDesembolsado()).isEqualByComparingTo("132559.52"); // + entrada
    assertThat(c.totalJuros()).isEqualByComparingTo("32559.52"); // total das parcelas − financiado
  }

  @Test
  void totaisSaemDaParcelaJaArredondada() {
    Calculado c = CalculadoraFinanciamento.simular(d("10000"), d("0"), d("1"), 12);
    assertThat(c.valorParcela()).isEqualByComparingTo("888.49");
    assertThat(c.totalParcelas())
        .isEqualByComparingTo("10661.88"); // 888,49 × 12, não o valor exato
    assertThat(c.totalJuros()).isEqualByComparingTo("661.88");
    assertThat(c.totalDesembolsado()).isEqualByComparingTo("10661.88");
  }

  @Test
  void taxaZeroDivideIgualmente() {
    Calculado c = CalculadoraFinanciamento.simular(d("12000"), d("2000"), d("0"), 10);
    assertThat(c.valorFinanciado()).isEqualByComparingTo("10000.00");
    assertThat(c.valorParcela()).isEqualByComparingTo("1000.00");
    assertThat(c.totalJuros()).isEqualByComparingTo("0.00");
    assertThat(c.totalDesembolsado()).isEqualByComparingTo("12000.00");
  }

  @Test
  void arredondamentoMeioParaCima() {
    // 100,00 em 3x sem juros = 33,333... → 33,33; total 99,99 (a diferença é do arredondamento da
    // parcela)
    Calculado c = CalculadoraFinanciamento.simular(d("100"), d("0"), d("0"), 3);
    assertThat(c.valorParcela()).isEqualByComparingTo("33.33");
    assertThat(c.totalParcelas()).isEqualByComparingTo("99.99");
    // 10,00 em 8x sem juros = 1,25 exato; 0,005 sobe: 1,005 → 1,01
    assertThat(CalculadoraFinanciamento.parcelaPrice(d("1.005"), d("0"), 1))
        .isEqualByComparingTo("1.01");
  }

  @Test
  void parcelaUnicaEPrazosLongos() {
    assertThat(CalculadoraFinanciamento.parcelaPrice(d("1000"), d("2"), 1))
        .isEqualByComparingTo("1020.00");
    assertThat(CalculadoraFinanciamento.parcelaPrice(d("200000"), d("1.2"), 120).signum())
        .isEqualTo(1);
  }

  @Test
  void derivadosDaPropostaNaoAlteramOsValoresInformados() {
    // Proposta: entrada 15.000, financiado 85.000, 36x de 3.100,00 (valores do banco, sem
    // recalcular)
    Calculado c = CalculadoraFinanciamento.derivar(d("15000"), d("85000"), d("3100.00"), 36);
    assertThat(c.valorFinanciado()).isNull();
    assertThat(c.valorParcela()).isNull();
    assertThat(c.totalParcelas()).isEqualByComparingTo("111600.00");
    assertThat(c.totalDesembolsado()).isEqualByComparingTo("126600.00");
    assertThat(c.totalJuros()).isEqualByComparingTo("26600.00");
  }
}
