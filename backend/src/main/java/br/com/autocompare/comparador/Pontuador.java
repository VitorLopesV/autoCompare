package br.com.autocompare.comparador;

import br.com.autocompare.comparador.ResultadoPontuacao.CriterioAvaliado;
import br.com.autocompare.comparador.ResultadoPontuacao.ItemRanking;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Regras de pontuação (docs/DECISOES.md, seção 3). Sem dependência do Spring: recebe os dados e
 * devolve o resultado, sempre do mesmo jeito para as mesmas entradas.
 */
public final class Pontuador {

  private static final MathContext MC = MathContext.DECIMAL128;
  private static final BigDecimal CEM = BigDecimal.valueOf(100);

  private Pontuador() {}

  /** Pontos e rótulo de um critério; {@code null} quando não há informação. */
  private record Avaliacao(String valor, String classificacao, BigDecimal pontos) {}

  public static Map<Criterio, BigDecimal> pesosPadrao() {
    Map<Criterio, BigDecimal> pesos = new EnumMap<>(Criterio.class);
    for (Criterio c : Criterio.values()) {
      pesos.put(c, c.pesoPadrao());
    }
    return pesos;
  }

  /**
   * Normaliza para somar 100. Critério omitido = peso 0. Exige pesos {@code >= 0} e ao menos um
   * {@code > 0}.
   */
  public static Map<Criterio, BigDecimal> normalizar(Map<Criterio, BigDecimal> pesos) {
    BigDecimal soma = BigDecimal.ZERO;
    for (BigDecimal p : pesos.values()) {
      if (p == null || p.signum() < 0) {
        throw new IllegalArgumentException("Os pesos não podem ser negativos.");
      }
      soma = soma.add(p);
    }
    if (soma.signum() == 0) {
      throw new IllegalArgumentException("Informe ao menos um peso maior que zero.");
    }
    Map<Criterio, BigDecimal> normalizados = new EnumMap<>(Criterio.class);
    for (Criterio c : Criterio.values()) {
      BigDecimal p = pesos.getOrDefault(c, BigDecimal.ZERO);
      normalizados.put(c, p.multiply(CEM).divide(soma, 4, RoundingMode.HALF_UP));
    }
    return normalizados;
  }

  /** Pontua e ordena. {@code pesos} já devem estar normalizados (ou ser os padrão). */
  public static ResultadoPontuacao pontuar(
      List<DadosVeiculo> veiculos,
      ModoPontuacao modo,
      Map<Criterio, BigDecimal> pesos,
      int anoAtual) {
    Integer anoMin =
        veiculos.stream()
            .map(DadosVeiculo::ano)
            .filter(a -> a != null)
            .min(Integer::compare)
            .orElse(null);
    Integer anoMax =
        veiculos.stream()
            .map(DadosVeiculo::ano)
            .filter(a -> a != null)
            .max(Integer::compare)
            .orElse(null);

    List<ItemRanking> itens = new ArrayList<>();
    for (DadosVeiculo v : veiculos) {
      itens.add(item(v, pesos, anoMin, anoMax, anoAtual));
    }
    // Do maior para o menor; sem nota no fim; a ordem de entrada desempata a exibição.
    itens.sort(
        Comparator.comparing(
            ItemRanking::nota, Comparator.nullsLast(Comparator.<BigDecimal>reverseOrder())));
    List<ItemRanking> ranking = new ArrayList<>();
    for (int i = 0; i < itens.size(); i++) {
      ItemRanking it = itens.get(i);
      Integer posicao = null;
      if (it.nota() != null) {
        posicao =
            i > 0 && itens.get(i - 1).nota().compareTo(it.nota()) == 0
                ? ranking.get(i - 1).posicao()
                : i + 1;
      }
      ranking.add(
          new ItemRanking(
              it.veiculoId(),
              it.descricao(),
              posicao,
              it.nota(),
              it.criterios(),
              it.naoInformados()));
    }
    Map<String, BigDecimal> usados = new LinkedHashMap<>();
    for (Criterio c : Criterio.values()) {
      usados.put(c.name(), pesos.getOrDefault(c, BigDecimal.ZERO));
    }
    return new ResultadoPontuacao(modo, usados, ranking);
  }

  private static ItemRanking item(
      DadosVeiculo v,
      Map<Criterio, BigDecimal> pesos,
      Integer anoMin,
      Integer anoMax,
      int anoAtual) {
    Map<Criterio, Avaliacao> avaliacoes = new EnumMap<>(Criterio.class);
    BigDecimal somaPesos = BigDecimal.ZERO;
    for (Criterio c : Criterio.values()) {
      Avaliacao a = avaliar(c, v, anoMin, anoMax, anoAtual);
      if (a != null) {
        avaliacoes.put(c, a);
        somaPesos = somaPesos.add(pesos.getOrDefault(c, BigDecimal.ZERO));
      }
    }
    boolean temNota = somaPesos.signum() > 0;
    BigDecimal nota = BigDecimal.ZERO;
    List<CriterioAvaliado> criterios = new ArrayList<>();
    List<String> naoInformados = new ArrayList<>();
    for (Criterio c : Criterio.values()) {
      Avaliacao a = avaliacoes.get(c);
      if (a == null) {
        naoInformados.add(c.rotulo());
        criterios.add(
            new CriterioAvaliado(c.name(), c.rotulo(), false, null, null, null, null, null));
        continue;
      }
      BigDecimal efetivo =
          temNota ? pesos.getOrDefault(c, BigDecimal.ZERO).divide(somaPesos, MC) : null;
      BigDecimal contribuicao = efetivo == null ? null : efetivo.multiply(a.pontos(), MC);
      if (contribuicao != null) {
        nota = nota.add(contribuicao);
      }
      criterios.add(
          new CriterioAvaliado(
              c.name(),
              c.rotulo(),
              true,
              a.valor(),
              a.classificacao(),
              a.pontos().setScale(2, RoundingMode.HALF_UP),
              efetivo == null ? null : efetivo.multiply(CEM, MC).setScale(2, RoundingMode.HALF_UP),
              contribuicao == null ? null : contribuicao.setScale(2, RoundingMode.HALF_UP)));
    }
    return new ItemRanking(
        v.id(),
        v.descricao(),
        null,
        temNota ? nota.setScale(2, RoundingMode.HALF_UP) : null,
        criterios,
        naoInformados);
  }

  private static Avaliacao avaliar(
      Criterio c, DadosVeiculo v, Integer anoMin, Integer anoMax, int anoAtual) {
    return switch (c) {
      case DOCUMENTACAO ->
          v.documentacao() == null
              ? null
              : novo(
                  v.documentacao().name(),
                  switch (v.documentacao()) {
                    case REGULAR -> 100;
                    case COM_PENDENCIAS -> 50;
                    case IRREGULAR -> 0;
                  });
      case ESTADO_CONSERVACAO ->
          v.estadoConservacao() == null
              ? null
              : novo(
                  v.estadoConservacao().name(),
                  switch (v.estadoConservacao()) {
                    case EXCELENTE -> 100;
                    case BOM -> 75;
                    case REGULAR -> 50;
                    case RUIM -> 0;
                  });
      case HISTORICO_ACIDENTES ->
          v.historicoAcidentes() == null
              ? null
              : novo(
                  v.historicoAcidentes().name(),
                  switch (v.historicoAcidentes()) {
                    case SEM_ACIDENTES -> 100;
                    case LEVES -> 75;
                    case MODERADOS -> 50;
                    case GRAVES -> 0;
                  });
      case HISTORICO_MANUTENCAO ->
          v.historicoManutencao() == null
              ? null
              : novo(
                  v.historicoManutencao().name(),
                  switch (v.historicoManutencao()) {
                    case COMPLETO -> 100;
                    case BOM -> 75;
                    case PARCIAL -> 50;
                    case SEM_HISTORICO -> 0; // "Sem histórico" é diferente de "Não informado"
                  });
      case PROPRIETARIOS -> proprietarios(v.quantidadeProprietarios());
      case PRECO_FIPE -> fipe(v.fipeDiferencaPercentual());
      case QUILOMETRAGEM -> quilometragem(v.quilometragem(), v.ano(), anoAtual);
      case ANO -> ano(v.ano(), anoMin, anoMax);
    };
  }

  private static Avaliacao novo(String classificacao, int pontos) {
    return new Avaliacao(classificacao, classificacao, BigDecimal.valueOf(pontos));
  }

  private static Avaliacao proprietarios(Integer qtd) {
    if (qtd == null) {
      return null;
    }
    int pontos = qtd <= 1 ? 100 : qtd == 2 ? 75 : qtd == 3 ? 50 : 0;
    return new Avaliacao(String.valueOf(qtd), null, BigDecimal.valueOf(pontos));
  }

  /** Faixas sobre a diferença percentual do valor anunciado em relação à FIPE. */
  private static Avaliacao fipe(BigDecimal diferencaPercentual) {
    if (diferencaPercentual == null) {
      return null; // FIPE indisponível: sem avaliação
    }
    BigDecimal d = diferencaPercentual;
    String valor = d.toPlainString() + "%";
    if (d.compareTo(BigDecimal.valueOf(-2)) < 0) {
      return new Avaliacao(valor, "ABAIXO", CEM);
    }
    if (d.compareTo(BigDecimal.valueOf(2)) <= 0) {
      return new Avaliacao(valor, "DENTRO", BigDecimal.valueOf(70));
    }
    if (d.compareTo(BigDecimal.TEN) <= 0) {
      return new Avaliacao(valor, "ACIMA", BigDecimal.valueOf(35));
    }
    return new Avaliacao(valor, "MUITO_ACIMA", BigDecimal.ZERO);
  }

  /** Quilometragem por ano de uso: {@code km / max(1, anoAtual - ano)}. */
  private static Avaliacao quilometragem(Integer km, Integer ano, int anoAtual) {
    if (km == null || ano == null) {
      return null;
    }
    long anos = Math.max(1, anoAtual - ano);
    BigDecimal porAno =
        BigDecimal.valueOf(km).divide(BigDecimal.valueOf(anos), 2, RoundingMode.HALF_UP);
    String valor = porAno.toPlainString() + " km/ano";
    if (porAno.compareTo(BigDecimal.valueOf(10_000)) <= 0) {
      return new Avaliacao(valor, "BAIXA", CEM);
    }
    if (porAno.compareTo(BigDecimal.valueOf(15_000)) <= 0) {
      return new Avaliacao(valor, "ADEQUADA", BigDecimal.valueOf(75));
    }
    if (porAno.compareTo(BigDecimal.valueOf(25_000)) <= 0) {
      return new Avaliacao(valor, "ELEVADA", BigDecimal.valueOf(50));
    }
    return new Avaliacao(valor, "MUITO_ELEVADA", BigDecimal.ZERO);
  }

  /** Proporcional entre o ano mais antigo e o mais recente da comparação. */
  private static Avaliacao ano(Integer ano, Integer anoMin, Integer anoMax) {
    if (ano == null) {
      return null;
    }
    BigDecimal pontos =
        anoMax.equals(anoMin)
            ? CEM
            : BigDecimal.valueOf(ano - anoMin)
                .multiply(CEM)
                .divide(BigDecimal.valueOf(anoMax - anoMin), MC);
    return new Avaliacao(String.valueOf(ano), null, pontos);
  }
}
