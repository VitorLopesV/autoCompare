package br.com.autocompare.financeiro.comparacao;

import static br.com.autocompare.financeiro.FinanceiroApiTest.proposta;
import static br.com.autocompare.financeiro.FinanceiroApiTest.simulacao;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.autocompare.ApiTestBase;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class ComparacaoFinanceiraApiTest extends ApiTestBase {

  static final String INEXISTENTE = "00000000-0000-0000-0000-000000000000";

  String instituicao;
  String simA; // 100k, entrada 20k, 1,49% 48x -> parcela 2344,99
  String simB; // 100k, entrada 30k, 1,99% 36x
  String prop; // proposta: entrada 10k, financiado 90k, 60x de 2.500

  private String enviar(String caminho, Object corpo, int esperado) throws Exception {
    return mvc.perform(post(caminho).contentType(MediaType.APPLICATION_JSON).content(corpo(corpo)))
        .andExpect(status().is(esperado))
        .andReturn()
        .getResponse()
        .getContentAsString();
  }

  private String id(String resposta) {
    return json.readTree(resposta).get("id").asString();
  }

  private String calcular(List<String> ids) throws Exception {
    return enviar("/api/comparacoes-financeiras/calcular", Map.of("registroIds", ids), 200);
  }

  @BeforeEach
  void criarRegistros() throws Exception {
    instituicao =
        id(enviar("/api/instituicoes", Map.of("nome", "Banco Alfa", "tipo", "Banco"), 201));
    simA = id(enviar("/api/registros-financeiros", simulacao(100000, 20000, 1.49, 48), 201));
    simB = id(enviar("/api/registros-financeiros", simulacao(100000, 30000, 1.99, 36), 201));
    prop =
        id(
            enviar(
                "/api/registros-financeiros",
                proposta(instituicao, 100000, 10000, 90000, 60, 2500),
                201));
  }

  private List<String> destaque(String resposta, String indicador) {
    for (var d : json.readTree(resposta).get("destaques")) {
      if (d.get("indicador").asString().equals(indicador)) {
        List<String> ids = new java.util.ArrayList<>();
        d.get("registroIds").forEach(n -> ids.add(n.asString()));
        return ids;
      }
    }
    return List.of();
  }

  @Test
  void calculaIndicadoresComOrigemEDestaques() throws Exception {
    String resposta = calcular(List.of(simA, simB, prop));
    mvc.perform(
            post("/api/comparacoes-financeiras/calcular")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("registroIds", List.of(simA, simB, prop)))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itens.length()").value(3))
        .andExpect(jsonPath("$.itens[0].valorParcela.valor").value(2344.99))
        .andExpect(jsonPath("$.itens[0].valorParcela.origem").value("CALCULADO"))
        .andExpect(jsonPath("$.itens[0].valorEntrada.origem").value("INFORMADO"))
        .andExpect(jsonPath("$.itens[2].valorParcela.valor").value(2500.0))
        .andExpect(jsonPath("$.itens[2].valorParcela.origem").value("INFORMADO"))
        .andExpect(jsonPath("$.itens[2].totalParcelas.valor").value(150000.0))
        .andExpect(jsonPath("$.itens[2].totalParcelas.origem").value("CALCULADO"))
        .andExpect(jsonPath("$.itens[2].taxaJurosMensal").doesNotExist())
        .andExpect(jsonPath("$.vencedor").doesNotExist());
    org.assertj.core.api.Assertions.assertThat(destaque(resposta, "MENOR_ENTRADA"))
        .containsExactly(prop);
    org.assertj.core.api.Assertions.assertThat(destaque(resposta, "MENOR_PRAZO"))
        .containsExactly(simB);
    org.assertj.core.api.Assertions.assertThat(destaque(resposta, "MENOR_PARCELA"))
        .containsExactly(simA);
  }

  @Test
  void exigeAoMenosDoisRegistros() throws Exception {
    mvc.perform(
            post("/api/comparacoes-financeiras/calcular")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("registroIds", List.of(simA)))))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fields.registroIds").exists());
  }

  @Test
  void rejeitaRegistroRepetidoEInexistente() throws Exception {
    enviar(
        "/api/comparacoes-financeiras/calcular", Map.of("registroIds", List.of(simA, simA)), 400);
    enviar(
        "/api/comparacoes-financeiras/calcular",
        Map.of("registroIds", List.of(simA, INEXISTENTE)),
        404);
  }

  @Test
  void salvaListaEBuscaComparacao() throws Exception {
    String cid =
        id(
            enviar(
                "/api/comparacoes-financeiras",
                Map.of("nome", "Banco x simulacao", "registroIds", List.of(simA, prop)),
                201));

    mvc.perform(get("/api/comparacoes-financeiras"))
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].nome").value("Banco x simulacao"))
        .andExpect(jsonPath("$[0].quantidadeRegistros").value(2));
    mvc.perform(get("/api/comparacoes-financeiras/" + cid))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itens.length()").value(2))
        .andExpect(jsonPath("$.destaques").isArray());
    mvc.perform(get("/api/comparacoes-financeiras/" + INEXISTENTE))
        .andExpect(status().isNotFound());
  }

  @Test
  void nomeObrigatorioAoSalvar() throws Exception {
    enviar(
        "/api/comparacoes-financeiras",
        Map.of("nome", " ", "registroIds", List.of(simA, simB)),
        400);
  }

  @Test
  void comparacaoSalvaNaoMudaQuandoORegistroEEditado() throws Exception {
    String cid =
        id(
            enviar(
                "/api/comparacoes-financeiras",
                Map.of("nome", "Copia", "registroIds", List.of(simA, simB)),
                201));

    mvc.perform(
            put("/api/registros-financeiros/" + simA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(simulacao(100000, 50000, 0.99, 12))))
        .andExpect(status().isOk());

    mvc.perform(get("/api/comparacoes-financeiras/" + cid))
        .andExpect(jsonPath("$.itens[0].valorEntrada.valor").value(20000.0))
        .andExpect(jsonPath("$.itens[0].quantidadeParcelas.valor").value(48.0))
        .andExpect(jsonPath("$.itens[0].valorParcela.valor").value(2344.99));
    mvc.perform(
            post("/api/comparacoes-financeiras/calcular")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("registroIds", List.of(simA, simB)))))
        .andExpect(jsonPath("$.itens[0].valorEntrada.valor").value(50000.0));
  }
}
