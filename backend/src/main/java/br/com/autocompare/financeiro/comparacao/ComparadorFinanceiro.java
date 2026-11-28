package br.com.autocompare.financeiro.comparacao;

import br.com.autocompare.financeiro.CalculadoraFinanciamento.Calculado;
import br.com.autocompare.financeiro.RegistroResposta;
import br.com.autocompare.financeiro.TipoRegistro;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Regras da comparação financeira (sem dependência do Spring). */
public final class ComparadorFinanceiro {

  private ComparadorFinanceiro() {}

  public static ResultadoComparacao comparar(List<RegistroResposta> registros) {
    List<ItemComparacao> itens = registros.stream().map(ComparadorFinanceiro::item).toList();
    return new ResultadoComparacao(itens, destaques(itens));
  }

  static ItemComparacao item(RegistroResposta r) {
    Calculado c = r.calculado();
    boolean simulacao = r.tipo() == TipoRegistro.SIMULACAO;
    return new ItemComparacao(
        r.id(),
        r.tipo(),
        r.veiculo(),
        r.instituicao(),
        Valor.informado(r.valorVeiculo()),
        Valor.informado(r.valorEntrada()),
        // Na simulação o sistema calcula o valor financiado e a parcela; na proposta eles são
        // exatamente o que foi informado.
        simulacao ? Valor.calculado(c.valorFinanciado()) : Valor.informado(r.valorFinanciado()),
        Valor.informado(r.taxaJurosMensal()),
        Valor.informado(r.quantidadeParcelas()),
        simulacao ? Valor.calculado(c.valorParcela()) : Valor.informado(r.valorParcela()),
        Valor.calculado(c.totalParcelas()),
        Valor.calculado(c.totalDesembolsado()),
        Valor.calculado(c.totalJuros()));
  }

  /**
   * Destaque de cada indicador só quando há dados suficientes e comparáveis: pelo menos dois
   * registros com o valor e valores que não sejam todos iguais (senão não há o que destacar).
   */
  static List<Destaque> destaques(List<ItemComparacao> itens) {
    List<Destaque> resultado = new ArrayList<>();
    for (IndicadorDestaque indicador : IndicadorDestaque.values()) {
      List<ItemComparacao> comValor = itens.stream().filter(i -> indicador.de(i) != null).toList();
      if (comValor.size() < 2) {
        continue;
      }
      BigDecimal menor =
          comValor.stream()
              .map(i -> indicador.de(i).valor())
              .min(Comparator.naturalOrder())
              .orElseThrow();
      List<ItemComparacao> melhores =
          comValor.stream().filter(i -> indicador.de(i).valor().compareTo(menor) == 0).toList();
      if (melhores.size() == comValor.size()) {
        continue;
      }
      resultado.add(
          new Destaque(indicador, melhores.stream().map(ItemComparacao::registroId).toList()));
    }
    return resultado;
  }
}
