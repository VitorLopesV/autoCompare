package br.com.autocompare.importacao;

import static br.com.autocompare.importacao.ImportacaoApiTest.URL_OLX;
import static br.com.autocompare.importacao.ImportacaoApiTest.html;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.autocompare.ApiTestBase;
import br.com.autocompare.veiculo.AnuncioStatus;
import br.com.autocompare.veiculo.EstadoVeiculo;
import br.com.autocompare.veiculo.Veiculo;
import br.com.autocompare.veiculo.VeiculoRepository;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class MonitoramentoTest extends ApiTestBase {

  @Autowired MonitoramentoAnuncios monitoramento;
  @Autowired MonitoramentoRotina rotina;
  @Autowired VeiculoRepository repositorio;

  UUID id;

  @BeforeEach
  void cadastrarVeiculoComLink() throws Exception {
    Map<String, Object> corpo = veiculo("Honda", "Civic", 2020, 118900);
    corpo.put("linkAnuncio", URL_OLX);
    String resposta =
        mvc.perform(
                post("/api/veiculos").contentType(MediaType.APPLICATION_JSON).content(corpo(corpo)))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    id = UUID.fromString(json.readTree(resposta).get("id").asString());
  }

  private Veiculo veiculoAtual() {
    return repositorio.findById(id).orElseThrow();
  }

  private String paginaComPreco(String preco) throws Exception {
    return html("olx-civic.html").replace("R$ 118.900", preco);
  }

  @Test
  void mudancaDeValorEhAtualizadaERegistradaComoBot() throws Exception {
    when(baixadorDePagina.baixar(URL_OLX))
        .thenReturn(new RespostaPagina(200, paginaComPreco("R$ 112.500")));

    assertThat(monitoramento.verificar(id)).isTrue();

    assertThat(veiculoAtual().getValorAnunciado()).isEqualByComparingTo("112500.00");
    assertThat(veiculoAtual().getAnuncioStatus()).isEqualTo(AnuncioStatus.ATIVO);
    mvc.perform(get("/api/historico").param("origem", "BOT"))
        .andExpect(jsonPath("$.total").value(1))
        .andExpect(jsonPath("$.itens[0].campo").value("Valor anunciado"))
        .andExpect(jsonPath("$.itens[0].valorAnterior").value("118900.00"))
        .andExpect(jsonPath("$.itens[0].novoValor").value("112500.00"))
        .andExpect(jsonPath("$.itens[0].origem").value("BOT"));
    mvc.perform(get("/api/veiculos/" + id))
        .andExpect(jsonPath("$.origens.valorAnunciado").value("AUTOMATICO"));
  }

  @Test
  void anuncioSemMudancaNaoGeraEvento() throws Exception {
    when(baixadorDePagina.baixar(URL_OLX))
        .thenReturn(new RespostaPagina(200, html("olx-civic.html")));
    assertThat(monitoramento.verificar(id)).isTrue();
    mvc.perform(get("/api/historico").param("origem", "BOT"))
        .andExpect(jsonPath("$.total").value(0));
  }

  @Test
  void anuncioRemovidoGeraEventoSemExcluirNemTrocarOEstado() throws Exception {
    when(baixadorDePagina.baixar(URL_OLX))
        .thenReturn(new RespostaPagina(200, html("olx-removido.html")));

    assertThat(monitoramento.verificar(id)).isTrue();

    Veiculo v = veiculoAtual(); // continua cadastrado
    assertThat(v.getAnuncioStatus()).isEqualTo(AnuncioStatus.REMOVIDO);
    assertThat(v.getEstado()).isEqualTo(EstadoVeiculo.DISPONIVEL); // não presume "vendido"
    assertThat(v.getValorAnunciado()).isEqualByComparingTo("118900.00");
    mvc.perform(get("/api/veiculos/" + id + "/historico").param("origem", "BOT"))
        .andExpect(jsonPath("$.total").value(1))
        .andExpect(jsonPath("$.itens[0].campo").value("Anúncio"))
        .andExpect(jsonPath("$.itens[0].valorAnterior").value("Ativo"))
        .andExpect(jsonPath("$.itens[0].novoValor").value("Removido"))
        .andExpect(jsonPath("$.itens[0].origem").value("BOT"));

    // Verificar de novo não repete o evento.
    monitoramento.verificar(id);
    mvc.perform(get("/api/historico").param("origem", "BOT"))
        .andExpect(jsonPath("$.total").value(1));
  }

  @Test
  void pagina404TambemContaComoAnuncioRemovido() {
    when(baixadorDePagina.baixar(URL_OLX)).thenReturn(new RespostaPagina(404, ""));
    assertThat(monitoramento.verificar(id)).isTrue();
    assertThat(veiculoAtual().getAnuncioStatus()).isEqualTo(AnuncioStatus.REMOVIDO);
  }

  @Test
  void anuncioQueVoltaAoArRegistraOEventoInverso() throws Exception {
    when(baixadorDePagina.baixar(URL_OLX)).thenReturn(new RespostaPagina(404, ""));
    monitoramento.verificar(id);
    when(baixadorDePagina.baixar(URL_OLX))
        .thenReturn(new RespostaPagina(200, html("olx-civic.html")));
    monitoramento.verificar(id);

    assertThat(veiculoAtual().getAnuncioStatus()).isEqualTo(AnuncioStatus.ATIVO);
    mvc.perform(get("/api/historico").param("origem", "BOT"))
        .andExpect(jsonPath("$.total").value(2))
        .andExpect(jsonPath("$.itens[0].valorAnterior").value("Removido"))
        .andExpect(jsonPath("$.itens[0].novoValor").value("Ativo"));
  }

  @Test
  void bloqueioOuFalhaDeRedeNaoAlteramNada() {
    when(baixadorDePagina.baixar(URL_OLX)).thenReturn(new RespostaPagina(403, ""));
    assertThat(monitoramento.verificar(id)).isFalse();

    when(baixadorDePagina.baixar(URL_OLX)).thenThrow(new FalhaDeAcessoException("timeout", null));
    assertThat(monitoramento.verificar(id)).isFalse();

    assertThat(veiculoAtual().getAnuncioStatus()).isNull();
    assertThat(
            jdbc.queryForObject(
                "select count(*) from evento_historico where origem = 'BOT'", Integer.class))
        .isZero();
  }

  @Test
  void rotinaVerificaTodosOsVeiculosComLinkEIgnoraOsDemais() throws Exception {
    // Veículo sem link: nunca é consultado.
    mvc.perform(
            post("/api/veiculos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(veiculo("Fiat", "Uno", 2012, 20000))))
        .andExpect(status().isCreated());
    when(baixadorDePagina.baixar(URL_OLX)).thenReturn(new RespostaPagina(404, ""));

    rotina.verificarTodos();

    assertThat(veiculoAtual().getAnuncioStatus()).isEqualTo(AnuncioStatus.REMOVIDO);
    assertThat(
            jdbc.queryForObject(
                "select count(*) from veiculo where anuncio_status is not null", Integer.class))
        .isEqualTo(1);
  }
}
