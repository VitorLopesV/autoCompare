package br.com.autocompare.comparador;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Resultado da pontuação. {@code pesos}: pesos usados, já normalizados (somam 100). {@code
 * ranking}: do melhor para o pior; empates têm a mesma posição.
 */
public record ResultadoPontuacao(
    ModoPontuacao modo, Map<String, BigDecimal> pesos, List<ItemRanking> ranking) {

  /**
   * {@code posicao} e {@code nota} são {@code null} quando nenhum critério pôde ser avaliado.
   * {@code naoInformados}: critérios sem informação (ficam fora da nota).
   */
  public record ItemRanking(
      UUID veiculoId,
      String descricao,
      Integer posicao,
      BigDecimal nota,
      List<CriterioAvaliado> criterios,
      List<String> naoInformados) {}

  /**
   * Como um critério contribuiu. Sem informação: {@code avaliado=false} e os campos numéricos ficam
   * {@code null}.
   */
  public record CriterioAvaliado(
      String chave,
      String rotulo,
      boolean avaliado,
      String valor,
      String classificacao,
      BigDecimal pontos,
      BigDecimal pesoEfetivo,
      BigDecimal contribuicao) {}
}
