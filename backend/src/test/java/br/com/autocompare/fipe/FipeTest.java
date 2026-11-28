package br.com.autocompare.fipe;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.autocompare.ApiTestBase;
import br.com.autocompare.comum.ExecutorDeRotinas;
import br.com.autocompare.veiculo.Combustivel;
import br.com.autocompare.veiculo.Veiculo;
import br.com.autocompare.veiculo.VeiculoRepository;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

class FipeTest extends ApiTestBase {

  @Autowired VeiculoRepository repositorio;
  @Autowired FipeRotina rotina;
  @Autowired ExecutorDeRotinas executor;

  // ---------- cálculo e classificação (unitários) ----------

  @Test
  void diferencaEmReaisEPercentualUsamSoOValorAnunciado() {
    BigDecimal anunciado = new BigDecimal("129500.00");
    BigDecimal fipe = new BigDecimal("124200.00");
    assertThat(FipeResposta.diferencaValor(anunciado, fipe)).isEqualByComparingTo("5300.00");
    assertThat(FipeResposta.diferencaPercentual(anunciado, fipe)).isEqualByComparingTo("4.27");
  }

  @Test
  void classificacaoNosQuatroCasos() {
    Veiculo acima = veiculoFipe("129500.00", "124200.00");
    Veiculo abaixo = veiculoFipe("110000.00", "124200.00");
    Veiculo igual = veiculoFipe("124200.00", "124200.00");
    Veiculo semFipe = veiculoFipe("124200.00", null);

    assertThat(FipeResposta.de(acima).classificacao()).isEqualTo(ClassificacaoFipe.ACIMA);
    assertThat(FipeResposta.de(abaixo).classificacao()).isEqualTo(ClassificacaoFipe.ABAIXO);
    assertThat(FipeResposta.de(abaixo).diferencaPercentual()).isEqualByComparingTo("-11.43");
    assertThat(FipeResposta.de(igual).classificacao()).isEqualTo(ClassificacaoFipe.IGUAL);
    assertThat(FipeResposta.de(igual).diferencaValor()).isEqualByComparingTo("0");

    FipeResposta indisponivel = FipeResposta.de(semFipe);
    assertThat(indisponivel.classificacao()).isEqualTo(ClassificacaoFipe.INDISPONIVEL);
    assertThat(indisponivel.valor()).isNull();
    assertThat(indisponivel.diferencaValor()).isNull();
    assertThat(indisponivel.diferencaPercentual()).isNull();
  }

  @Test
  void valorDesejadoNaoEntraNoCalculo() {
    Veiculo v = veiculoFipe("129500.00", "124200.00");
    v.setValorDesejado(new BigDecimal("100000.00"));
    assertThat(FipeResposta.de(v).diferencaValor()).isEqualByComparingTo("5300.00");
  }

  private static Veiculo veiculoFipe(String anunciado, String fipe) {
    Veiculo v = new Veiculo();
    v.setValorAnunciado(new BigDecimal(anunciado));
    v.setFipeValor(fipe == null ? null : new BigDecimal(fipe));
    v.setFipeMesReferencia(fipe == null ? null : "2026-11");
    return v;
  }

  // ---------- correspondência (unitários) ----------

  private static final List<FipeItem> MARCAS =
      List.of(
          new FipeItem("1", "Fiat"),
          new FipeItem("26", "Hyundai"),
          new FipeItem("59", "VW - VolksWagen"),
          new FipeItem("23", "GM - Chevrolet"));

  @Test
  void marcaCorrespondeMesmoComPrefixoDaFipe() {
    assertThat(FipeCorrespondencia.escolherMarca(MARCAS, "Volkswagen"))
        .get()
        .extracting(FipeItem::code)
        .isEqualTo("59");
    assertThat(FipeCorrespondencia.escolherMarca(MARCAS, "chevrolet"))
        .get()
        .extracting(FipeItem::code)
        .isEqualTo("23");
    assertThat(FipeCorrespondencia.escolherMarca(MARCAS, "Fiat"))
        .get()
        .extracting(FipeItem::code)
        .isEqualTo("1");
    assertThat(FipeCorrespondencia.escolherMarca(MARCAS, "Marca Inexistente")).isEmpty();
  }

  private static final List<FipeItem> MODELOS =
      List.of(
          new FipeItem("1", "Civic Sedan LX 1.8/1.8 Flex 16V Aut. 4p"),
          new FipeItem("2", "Civic Sedan EXL 2.0 Flex 16V Aut. 4p"),
          new FipeItem("3", "Civic Sedan EXR 2.0 Flex 16V Aut. 4p"),
          new FipeItem("4", "Fit LX 1.4 Flex"));

  @Test
  void modeloExigeTodasAsPalavrasDeModeloEVersao() {
    assertThat(FipeCorrespondencia.escolherModelo(MODELOS, "Civic", "EXL 2.0"))
        .get()
        .extracting(FipeItem::code)
        .isEqualTo("2");
    assertThat(FipeCorrespondencia.escolherModelo(MODELOS, "Fit", "LX"))
        .get()
        .extracting(FipeItem::code)
        .isEqualTo("4");
  }

  @Test
  void modeloAmbiguoOuSemVersaoNaoEhEstimado() {
    // "Civic" sozinho serve para vários modelos da FIPE: sem correspondência confiável.
    assertThat(FipeCorrespondencia.escolherModelo(MODELOS, "Civic", null)).isEmpty();
    assertThat(FipeCorrespondencia.escolherModelo(MODELOS, "Civic", "Touring")).isEmpty();
  }

  @Test
  void anoEscolhePeloAnoModeloECombustivel() {
    List<FipeItem> anos =
        List.of(
            new FipeItem("2019-1", "2019 Gasolina"),
            new FipeItem("2020-1", "2020 Gasolina"),
            new FipeItem("2020-5", "2020 Flex"),
            new FipeItem("2021-1", "2021 Gasolina"));
    assertThat(FipeCorrespondencia.escolherAno(anos, 2020, Combustivel.FLEX))
        .get()
        .extracting(FipeItem::code)
        .isEqualTo("2020-5");
    assertThat(FipeCorrespondencia.escolherAno(anos, 2020, Combustivel.GASOLINA))
        .get()
        .extracting(FipeItem::code)
        .isEqualTo("2020-1");
    assertThat(FipeCorrespondencia.escolherAno(anos, 2021, Combustivel.FLEX))
        .get()
        .extracting(FipeItem::code)
        .isEqualTo("2021-1");
    assertThat(FipeCorrespondencia.escolherAno(anos, 2020, Combustivel.DIESEL)).isEmpty();
    assertThat(FipeCorrespondencia.escolherAno(anos, 2010, Combustivel.FLEX)).isEmpty();
  }

  @Test
  void convertePrecoEMesDeReferencia() {
    assertThat(FipeCorrespondencia.valor("R$ 124.200,00")).isEqualByComparingTo("124200.00");
    assertThat(FipeCorrespondencia.valor("R$ 14.099,50")).isEqualByComparingTo("14099.50");
    assertThat(FipeCorrespondencia.mesReferencia("novembro de 2026")).isEqualTo("2026-11");
    assertThat(FipeCorrespondencia.mesReferencia("março de 2026")).isEqualTo("2026-03");
    assertThat(FipeCorrespondencia.mesReferencia("lixo")).isNull();
  }

  // ---------- integração ----------

  private String criar(Map<String, Object> corpo) throws Exception {
    MvcResult r =
        mvc.perform(
                post("/api/veiculos").contentType(MediaType.APPLICATION_JSON).content(corpo(corpo)))
            .andExpect(status().isCreated())
            .andReturn();
    return json.readTree(r.getResponse().getContentAsString()).get("id").asString();
  }

  @Test
  void cadastroConsultaAFipeERegistraNoHistoricoComoBot() throws Exception {
    when(fipeClient.consultar(eq("Honda"), eq("Civic"), any(), eq(2020), any()))
        .thenReturn(Optional.of(new FipeConsulta(new BigDecimal("124200.00"), "2026-11")));
    String id = criar(veiculo("Honda", "Civic", 2020, 129500));

    mvc.perform(get("/api/veiculos/" + id))
        .andExpect(jsonPath("$.fipe.valor").value(124200.0))
        .andExpect(jsonPath("$.fipe.mesReferencia").value("2026-11"))
        .andExpect(jsonPath("$.fipe.diferencaValor").value(5300.0))
        .andExpect(jsonPath("$.fipe.diferencaPercentual").value(4.27))
        .andExpect(jsonPath("$.fipe.classificacao").value("ACIMA"))
        .andExpect(jsonPath("$.fipe.atualizadoEm").isNotEmpty());

    mvc.perform(get("/api/historico").param("origem", "BOT"))
        .andExpect(jsonPath("$.total").value(1))
        .andExpect(jsonPath("$.itens[0].campo").value("Valor FIPE"))
        .andExpect(jsonPath("$.itens[0].novoValor").value("124200.00"));

    mvc.perform(get("/api/veiculos"))
        .andExpect(jsonPath("$.itens[0].fipe.classificacao").value("ACIMA"));
  }

  @Test
  void semCorrespondenciaConfiavelODetalheDizFipeIndisponivel() throws Exception {
    // o mock devolve Optional vazio por padrão
    String id = criar(veiculo("Honda", "Civic", 2020, 129500));
    mvc.perform(get("/api/veiculos/" + id))
        .andExpect(jsonPath("$.fipe.classificacao").value("INDISPONIVEL"))
        .andExpect(jsonPath("$.fipe.valor").isEmpty())
        .andExpect(jsonPath("$.fipe.diferencaValor").isEmpty())
        .andExpect(jsonPath("$.fipe.diferencaPercentual").isEmpty())
        .andExpect(jsonPath("$.fipe.mesReferencia").isEmpty());
    mvc.perform(get("/api/historico").param("origem", "BOT"))
        .andExpect(jsonPath("$.total").value(0));
  }

  @Test
  void falhaDaFonteNaoQuebraOCadastroNemAEdicao() throws Exception {
    when(fipeClient.consultar(anyString(), anyString(), any(), anyInt(), any()))
        .thenThrow(new FipeIndisponivelException("sem internet", null));
    String id = criar(veiculo("Honda", "Civic", 2020, 129500));

    Map<String, Object> editado = veiculo("Honda", "Civic Touring", 2020, 129500);
    mvc.perform(
            put("/api/veiculos/" + id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(editado)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.modelo").value("Civic Touring"))
        .andExpect(jsonPath("$.fipe.classificacao").value("INDISPONIVEL"));
  }

  @Test
  void editarMarcaModeloVersaoOuAnoConsultaAFipeDeNovo() throws Exception {
    String id = criar(veiculo("Honda", "Civic", 2020, 129500));
    when(fipeClient.consultar(eq("Honda"), eq("Civic"), any(), eq(2021), any()))
        .thenReturn(Optional.of(new FipeConsulta(new BigDecimal("130000.00"), "2026-11")));

    mvc.perform(
            put("/api/veiculos/" + id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(veiculo("Honda", "Civic", 2021, 129500))))
        .andExpect(jsonPath("$.fipe.valor").value(130000.0))
        .andExpect(jsonPath("$.fipe.classificacao").value("ABAIXO"));
  }

  @Test
  void rotinaAtualizaVencidosERegistraMudancasComoBot() throws Exception {
    when(fipeClient.consultar(anyString(), anyString(), any(), anyInt(), any()))
        .thenReturn(Optional.of(new FipeConsulta(new BigDecimal("100000.00"), "2026-10")));
    String id = criar(veiculo("Honda", "Civic", 2020, 129500));

    // Consulta recente: a rotina não mexe.
    rotina.atualizarVencidos();
    mvc.perform(get("/api/historico").param("origem", "BOT"))
        .andExpect(jsonPath("$.total").value(1));

    // Consulta com mais de 7 dias e o valor mudou: a rotina atualiza.
    jdbc.update(
        "update veiculo set fipe_consultado_em = ? where id = ?",
        OffsetDateTime.now().minusDays(8),
        UUID.fromString(id));
    when(fipeClient.consultar(anyString(), anyString(), any(), anyInt(), any()))
        .thenReturn(Optional.of(new FipeConsulta(new BigDecimal("101500.00"), "2026-11")));
    rotina.atualizarVencidos();

    mvc.perform(get("/api/historico").param("origem", "BOT"))
        .andExpect(jsonPath("$.total").value(2))
        .andExpect(jsonPath("$.itens[0].valorAnterior").value("100000.00"))
        .andExpect(jsonPath("$.itens[0].novoValor").value("101500.00"))
        .andExpect(jsonPath("$.itens[0].origem").value("BOT"));
    mvc.perform(get("/api/veiculos/" + id))
        .andExpect(jsonPath("$.fipe.mesReferencia").value("2026-11"));
  }

  @Test
  void rotinaVencidaRodaAoLigarERotinaRecenteNao() {
    AtomicInteger execucoes = new AtomicInteger();
    Duration intervalo = Duration.ofHours(24);

    // Nunca rodou (computador ficou desligado): roda logo.
    assertThat(executor.executarSeVencida("teste", intervalo, execucoes::incrementAndGet)).isTrue();
    // Acabou de rodar: não roda de novo.
    assertThat(executor.executarSeVencida("teste", intervalo, execucoes::incrementAndGet))
        .isFalse();
    assertThat(execucoes.get()).isEqualTo(1);

    // Passou do prazo enquanto o back-end esteve desligado: roda uma vez ao ligar.
    jdbc.update(
        "update execucao_rotina set ultima_execucao = ? where nome = 'teste'",
        OffsetDateTime.now().minusDays(3));
    assertThat(executor.executarSeVencida("teste", intervalo, execucoes::incrementAndGet)).isTrue();
    assertThat(execucoes.get()).isEqualTo(2);
  }

  @Test
  void rotinaQueFalhaNaoEhMarcadaComoExecutada() {
    boolean rodou =
        executor.executarSeVencida(
            "quebra",
            Duration.ofHours(1),
            () -> {
              throw new FipeIndisponivelException("fora do ar", null);
            });
    assertThat(rodou).isFalse();
    assertThat(
            jdbc.queryForObject(
                "select count(*) from execucao_rotina where nome = 'quebra'", Integer.class))
        .isZero();
  }
}
