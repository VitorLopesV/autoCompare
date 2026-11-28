package br.com.autocompare.comparador;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.autocompare.comparador.ResultadoPontuacao.CriterioAvaliado;
import br.com.autocompare.comparador.ResultadoPontuacao.ItemRanking;
import br.com.autocompare.veiculo.Documentacao;
import br.com.autocompare.veiculo.EstadoConservacao;
import br.com.autocompare.veiculo.HistoricoAcidentes;
import br.com.autocompare.veiculo.HistoricoManutencao;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PontuadorTest {

  static final int ANO_ATUAL = 2026;

  private static BigDecimal d(String v) {
    return new BigDecimal(v);
  }

  /** Veículo sem nenhuma informação de avaliação. */
  private static DadosVeiculo vazio(String nome, Integer ano) {
    return new DadosVeiculo(
        UUID.randomUUID(),
        nome,
        null,
        "Marca",
        nome,
        ano,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null);
  }

  private static DadosVeiculo comDocEConservacao(
      String nome, Documentacao doc, EstadoConservacao conservacao) {
    DadosVeiculo v = vazio(nome, null);
    return new DadosVeiculo(
        v.id(),
        nome,
        null,
        "Marca",
        nome,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        conservacao,
        null,
        null,
        null,
        doc,
        null);
  }

  private static DadosVeiculo completo(String nome, int ano, int km, String fipePercentual) {
    return new DadosVeiculo(
        UUID.randomUUID(),
        nome,
        null,
        "Marca",
        nome,
        ano,
        null,
        null,
        null,
        km,
        d("100000"),
        null,
        d("100000"),
        d(fipePercentual),
        EstadoConservacao.EXCELENTE,
        HistoricoManutencao.COMPLETO,
        HistoricoAcidentes.SEM_ACIDENTES,
        1,
        Documentacao.REGULAR,
        null);
  }

  private static ItemRanking item(ResultadoPontuacao r, String descricao) {
    return r.ranking().stream()
        .filter(i -> i.descricao().equals(descricao))
        .findFirst()
        .orElseThrow();
  }

  private static CriterioAvaliado criterio(ItemRanking i, Criterio c) {
    return i.criterios().stream().filter(x -> x.chave().equals(c.name())).findFirst().orElseThrow();
  }

  @Test
  void pesosPadraoSomam100EBatemComAsTabelaDoReadme() {
    Map<Criterio, BigDecimal> p = Pontuador.pesosPadrao();
    assertThat(p.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add))
        .isEqualByComparingTo("100");
    assertThat(p.get(Criterio.DOCUMENTACAO)).isEqualByComparingTo("20");
    assertThat(p.get(Criterio.ESTADO_CONSERVACAO)).isEqualByComparingTo("20");
    assertThat(p.get(Criterio.HISTORICO_ACIDENTES)).isEqualByComparingTo("15");
    assertThat(p.get(Criterio.HISTORICO_MANUTENCAO)).isEqualByComparingTo("15");
    assertThat(p.get(Criterio.PROPRIETARIOS)).isEqualByComparingTo("10");
    assertThat(p.get(Criterio.PRECO_FIPE)).isEqualByComparingTo("10");
    assertThat(p.get(Criterio.QUILOMETRAGEM)).isEqualByComparingTo("5");
    assertThat(p.get(Criterio.ANO)).isEqualByComparingTo("5");
  }

  @Test
  void veiculoPerfeitoTiraCemEAContribuicaoSomaANota() {
    // 2 anos de uso e 20.000 km = 10.000 km/ano (baixa); FIPE -5% (abaixo); ano mais novo.
    ResultadoPontuacao r =
        Pontuador.pontuar(
            List.of(
                completo("Novo", 2024, 20000, "-5.00"), completo("Velho", 2020, 90000, "12.00")),
            ModoPontuacao.PADRAO,
            Pontuador.pesosPadrao(),
            ANO_ATUAL);

    ItemRanking novo = item(r, "Novo");
    assertThat(novo.nota()).isEqualByComparingTo("100.00");
    assertThat(novo.posicao()).isEqualTo(1);
    assertThat(novo.naoInformados()).isEmpty();
    assertThat(criterio(novo, Criterio.DOCUMENTACAO).contribuicao()).isEqualByComparingTo("20.00");
    assertThat(criterio(novo, Criterio.PRECO_FIPE).classificacao()).isEqualTo("ABAIXO");
    assertThat(criterio(novo, Criterio.QUILOMETRAGEM).classificacao()).isEqualTo("BAIXA");

    // Velho: FIPE muito acima (0), 15.000 km/ano => adequada (75) e ano mais antigo (0).
    ItemRanking velho = item(r, "Velho");
    assertThat(criterio(velho, Criterio.PRECO_FIPE).pontos()).isEqualByComparingTo("0");
    assertThat(criterio(velho, Criterio.QUILOMETRAGEM).pontos()).isEqualByComparingTo("75");
    assertThat(criterio(velho, Criterio.ANO).pontos()).isEqualByComparingTo("0");
    // 20+20+15+15+10 (=80) + FIPE 0 + km 5*75% (=3,75) + ano 0 = 83,75
    assertThat(velho.nota()).isEqualByComparingTo("83.75");
    assertThat(velho.posicao()).isEqualTo(2);
  }

  @Test
  void faixasDeFipeEQuilometragem() {
    List<DadosVeiculo> vs =
        List.of(
            completo("F-2", 2024, 1, "-2.00"),
            completo("F0", 2024, 1, "0.00"),
            completo("F2", 2024, 1, "2.00"),
            completo("F2.01", 2024, 1, "2.01"),
            completo("F10", 2024, 1, "10.00"),
            completo("F10.01", 2024, 1, "10.01"));
    ResultadoPontuacao r =
        Pontuador.pontuar(vs, ModoPontuacao.PADRAO, Pontuador.pesosPadrao(), ANO_ATUAL);
    assertThat(criterio(item(r, "F-2"), Criterio.PRECO_FIPE).pontos()).isEqualByComparingTo("70");
    assertThat(criterio(item(r, "F0"), Criterio.PRECO_FIPE).pontos()).isEqualByComparingTo("70");
    assertThat(criterio(item(r, "F2"), Criterio.PRECO_FIPE).pontos()).isEqualByComparingTo("70");
    assertThat(criterio(item(r, "F2.01"), Criterio.PRECO_FIPE).pontos()).isEqualByComparingTo("35");
    assertThat(criterio(item(r, "F10"), Criterio.PRECO_FIPE).pontos()).isEqualByComparingTo("35");
    assertThat(criterio(item(r, "F10.01"), Criterio.PRECO_FIPE).pontos()).isEqualByComparingTo("0");

    // km por ano: 10.000 -> 100; 15.000 -> 75; 25.000 -> 50; acima -> 0 (ano 2024, 2 anos de uso)
    List<DadosVeiculo> kms =
        List.of(
            completo("k10", 2024, 20000, "0"),
            completo("k15", 2024, 30000, "0"),
            completo("k25", 2024, 50000, "0"),
            completo("k26", 2024, 50002, "0"));
    ResultadoPontuacao rk =
        Pontuador.pontuar(kms, ModoPontuacao.PADRAO, Pontuador.pesosPadrao(), ANO_ATUAL);
    assertThat(criterio(item(rk, "k10"), Criterio.QUILOMETRAGEM).pontos())
        .isEqualByComparingTo("100");
    assertThat(criterio(item(rk, "k15"), Criterio.QUILOMETRAGEM).pontos())
        .isEqualByComparingTo("75");
    assertThat(criterio(item(rk, "k25"), Criterio.QUILOMETRAGEM).pontos())
        .isEqualByComparingTo("50");
    assertThat(criterio(item(rk, "k26"), Criterio.QUILOMETRAGEM).pontos())
        .isEqualByComparingTo("0");
  }

  @Test
  void carroDoAnoUsaUmAnoDeUsoMinimoParaAQuilometragem() {
    // ano atual: max(1, 0) = 1 -> 12.000 km/ano => adequada
    DadosVeiculo v = completo("Zero", ANO_ATUAL, 12000, "0");
    ResultadoPontuacao r =
        Pontuador.pontuar(
            List.of(v, completo("Outro", 2020, 1000, "0")),
            ModoPontuacao.PADRAO,
            Pontuador.pesosPadrao(),
            ANO_ATUAL);
    assertThat(criterio(item(r, "Zero"), Criterio.QUILOMETRAGEM).classificacao())
        .isEqualTo("ADEQUADA");
  }

  @Test
  void anoEhProporcionalEntreOMaisAntigoEOMaisRecente() {
    List<DadosVeiculo> vs =
        List.of(vazio("a2010", 2010), vazio("a2015", 2015), vazio("a2020", 2020));
    ResultadoPontuacao r =
        Pontuador.pontuar(vs, ModoPontuacao.PADRAO, Pontuador.pesosPadrao(), ANO_ATUAL);
    assertThat(criterio(item(r, "a2010"), Criterio.ANO).pontos()).isEqualByComparingTo("0");
    assertThat(criterio(item(r, "a2015"), Criterio.ANO).pontos()).isEqualByComparingTo("50");
    assertThat(criterio(item(r, "a2020"), Criterio.ANO).pontos()).isEqualByComparingTo("100");

    ResultadoPontuacao iguais =
        Pontuador.pontuar(
            List.of(vazio("x", 2018), vazio("y", 2018)),
            ModoPontuacao.PADRAO,
            Pontuador.pesosPadrao(),
            ANO_ATUAL);
    assertThat(criterio(item(iguais, "x"), Criterio.ANO).pontos()).isEqualByComparingTo("100");
  }

  @Test
  void criterioSemInformacaoFicaForaERenormalizaOsPesos() {
    // Só documentação (20) e conservação (20) informadas: pesos efetivos 50% / 50%.
    // Documentação com pendências = 50; conservação boa = 75 -> nota 62,50.
    DadosVeiculo v = comDocEConservacao("B", Documentacao.COM_PENDENCIAS, EstadoConservacao.BOM);
    ResultadoPontuacao r =
        Pontuador.pontuar(
            List.of(v, comDocEConservacao("C", Documentacao.COM_PENDENCIAS, EstadoConservacao.BOM)),
            ModoPontuacao.PADRAO,
            Pontuador.pesosPadrao(),
            ANO_ATUAL);
    ItemRanking b = item(r, "B");
    assertThat(b.nota()).isEqualByComparingTo("62.50");
    assertThat(criterio(b, Criterio.DOCUMENTACAO).pesoEfetivo()).isEqualByComparingTo("50.00");
    assertThat(criterio(b, Criterio.DOCUMENTACAO).contribuicao()).isEqualByComparingTo("25.00");
    assertThat(criterio(b, Criterio.ESTADO_CONSERVACAO).contribuicao())
        .isEqualByComparingTo("37.50");
    assertThat(criterio(b, Criterio.HISTORICO_ACIDENTES).avaliado()).isFalse();
    assertThat(criterio(b, Criterio.HISTORICO_ACIDENTES).pontos()).isNull();
    assertThat(b.naoInformados()).contains("Histórico de acidentes", "Quilometragem");
  }

  @Test
  void semHistoricoDeManutencaoEhZeroENaoInformadoEhExcluido() {
    DadosVeiculo semHistorico =
        new DadosVeiculo(
            UUID.randomUUID(),
            "SemHist",
            null,
            "M",
            "m",
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            HistoricoManutencao.SEM_HISTORICO,
            null,
            null,
            null,
            null);
    DadosVeiculo naoInformado = vazio("NaoInf", null);
    ResultadoPontuacao r =
        Pontuador.pontuar(
            List.of(semHistorico, naoInformado),
            ModoPontuacao.PADRAO,
            Pontuador.pesosPadrao(),
            ANO_ATUAL);
    ItemRanking s = item(r, "SemHist");
    assertThat(criterio(s, Criterio.HISTORICO_MANUTENCAO).avaliado()).isTrue();
    assertThat(s.nota()).isEqualByComparingTo("0.00");
    assertThat(s.posicao()).isEqualTo(1); // tem nota (zero) e fica à frente de quem não tem nada
    ItemRanking n = item(r, "NaoInf");
    assertThat(n.nota()).isNull();
    assertThat(n.posicao()).isNull();
    assertThat(r.ranking().get(1).descricao()).isEqualTo("NaoInf"); // sem nota, no fim
  }

  @Test
  void empatesTemAMesmaPosicaoEAProximaPula() {
    List<DadosVeiculo> vs =
        List.of(
            comDocEConservacao("P1", Documentacao.REGULAR, EstadoConservacao.EXCELENTE),
            comDocEConservacao("P2a", Documentacao.REGULAR, EstadoConservacao.REGULAR),
            comDocEConservacao("P2b", Documentacao.REGULAR, EstadoConservacao.REGULAR),
            comDocEConservacao("P4", Documentacao.IRREGULAR, EstadoConservacao.RUIM));
    ResultadoPontuacao r =
        Pontuador.pontuar(vs, ModoPontuacao.PADRAO, Pontuador.pesosPadrao(), ANO_ATUAL);
    assertThat(r.ranking().stream().map(ItemRanking::posicao)).containsExactly(1, 2, 2, 4);
  }

  @Test
  void pesosPersonalizadosSaoNormalizadosParaSomar100() {
    Map<Criterio, BigDecimal> n =
        Pontuador.normalizar(
            Map.of(Criterio.DOCUMENTACAO, d("3"), Criterio.ESTADO_CONSERVACAO, d("1")));
    assertThat(n.get(Criterio.DOCUMENTACAO)).isEqualByComparingTo("75");
    assertThat(n.get(Criterio.ESTADO_CONSERVACAO)).isEqualByComparingTo("25");
    assertThat(n.get(Criterio.ANO)).isEqualByComparingTo("0"); // omitido = peso 0

    // Mesma proporção, escalas diferentes: mesmo resultado.
    assertThat(
            Pontuador.normalizar(
                Map.of(Criterio.DOCUMENTACAO, d("30"), Criterio.ESTADO_CONSERVACAO, d("10"))))
        .isEqualTo(n);

    // Doc 100 x conservação 0, com pesos 3:1 => nota 75
    DadosVeiculo v = comDocEConservacao("V", Documentacao.REGULAR, EstadoConservacao.RUIM);
    ResultadoPontuacao r =
        Pontuador.pontuar(List.of(v, v), ModoPontuacao.PERSONALIZADO, n, ANO_ATUAL);
    assertThat(r.ranking().get(0).nota()).isEqualByComparingTo("75.00");
    assertThat(r.pesos().get("DOCUMENTACAO")).isEqualByComparingTo("75");
  }

  @Test
  void pesosInvalidosSaoRecusados() {
    assertThatThrownBy(() -> Pontuador.normalizar(Map.of(Criterio.ANO, d("-1"))))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> Pontuador.normalizar(Map.of(Criterio.ANO, d("0"))))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void criterioComPesoZeroNaoContribuiENadaAvaliadoComPesoDaSemNota() {
    // Só a documentação tem peso, mas o veículo só informou o ano: nada com peso foi avaliado.
    Map<Criterio, BigDecimal> soDoc = Pontuador.normalizar(Map.of(Criterio.DOCUMENTACAO, d("1")));
    ResultadoPontuacao r =
        Pontuador.pontuar(
            List.of(vazio("a", 2020), vazio("b", 2021)),
            ModoPontuacao.PERSONALIZADO,
            soDoc,
            ANO_ATUAL);
    assertThat(r.ranking()).allSatisfy(i -> assertThat(i.nota()).isNull());
  }

  @Test
  void ordemDeEntradaNaoMudaANota() {
    DadosVeiculo a = completo("A", 2024, 20000, "-5");
    DadosVeiculo b = completo("B", 2020, 90000, "12");
    BigDecimal n1 =
        item(
                Pontuador.pontuar(
                    List.of(a, b), ModoPontuacao.PADRAO, Pontuador.pesosPadrao(), ANO_ATUAL),
                "B")
            .nota();
    BigDecimal n2 =
        item(
                Pontuador.pontuar(
                    List.of(b, a), ModoPontuacao.PADRAO, Pontuador.pesosPadrao(), ANO_ATUAL),
                "B")
            .nota();
    assertThat(n1).isEqualByComparingTo(n2);
  }
}
