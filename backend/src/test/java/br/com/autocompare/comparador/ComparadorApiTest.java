package br.com.autocompare.comparador;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.autocompare.ApiTestBase;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import tools.jackson.databind.JsonNode;

class ComparadorApiTest extends ApiTestBase {

  static final String INEXISTENTE = "00000000-0000-0000-0000-000000000000";
  static final int ANO = java.time.Year.now().getValue();

  String barato; // mais barato, menos km, mais novo, tudo em ordem
  String caro; // mais caro, mais km, mais velho, conservação ruim
  String incompleto; // só o básico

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

  private String criar(Map<String, Object> corpo) throws Exception {
    return id(enviar("/api/veiculos", corpo, 201));
  }

  private static Map<String, Object> mapa(Object... kv) {
    Map<String, Object> m = new LinkedHashMap<>();
    for (int i = 0; i < kv.length; i += 2) {
      m.put((String) kv[i], kv[i + 1]);
    }
    return m;
  }

  private JsonNode ranking(String resposta, String veiculoId) {
    for (JsonNode n : json.readTree(resposta).get("ranking")) {
      if (n.get("veiculoId").asString().equals(veiculoId)) {
        return n;
      }
    }
    throw new AssertionError("veículo fora do ranking");
  }

  private List<String> idsDoDestaque(String resposta, String chave) {
    List<String> ids = new ArrayList<>();
    for (JsonNode d : json.readTree(resposta).get("destaques")) {
      if (d.get("chave").asString().equals(chave)) {
        d.get("veiculoIds").forEach(n -> ids.add(n.asString()));
      }
    }
    return ids;
  }

  @BeforeEach
  void criarVeiculos() throws Exception {
    Map<String, Object> a = veiculo("Honda", "Civic", ANO - 2, 100000);
    a.putAll(
        mapa(
            "quilometragem", 20000,
            "estadoConservacao", "EXCELENTE",
            "historicoManutencao", "COMPLETO",
            "historicoAcidentes", "SEM_ACIDENTES",
            "quantidadeProprietarios", 1,
            "documentacao", "REGULAR"));
    barato = criar(a);

    Map<String, Object> b = veiculo("Toyota", "Corolla", ANO - 6, 130000);
    b.putAll(
        mapa(
            "quilometragem", 150000,
            "estadoConservacao", "RUIM",
            "historicoManutencao", "PARCIAL",
            "historicoAcidentes", "MODERADOS",
            "quantidadeProprietarios", 3,
            "documentacao", "COM_PENDENCIAS"));
    caro = criar(b);

    Map<String, Object> c = veiculo("Fiat", "Uno", ANO - 10, 20000);
    incompleto = criar(c);

    // FIPE de 100.000 para o primeiro (anunciado igual => dentro da referência).
    jdbc.update(
        "update veiculo set fipe_valor = 105000, fipe_consultado_em = now() where id = ?::uuid",
        barato);
  }

  // ---------- seleção ----------

  @Test
  void recusaMenosDeDoisRepetidosEInexistentes() throws Exception {
    enviar("/api/comparador/destaques", Map.of("veiculoIds", List.of(barato)), 400);
    enviar("/api/comparador/destaques", Map.of("veiculoIds", List.of(barato, barato)), 400);
    enviar("/api/comparador/destaques", Map.of("veiculoIds", List.of(barato, INEXISTENTE)), 404);
    enviar("/api/comparador/pontuacao", Map.of("veiculoIds", List.of(barato)), 400);
    enviar("/api/comparador/pontuacao", Map.of("veiculoIds", List.of(caro, caro)), 400);
  }

  // ---------- destaques ----------

  @Test
  void destaquesUsamSoDadosComparaveis() throws Exception {
    String r =
        enviar(
            "/api/comparador/destaques",
            Map.of("veiculoIds", List.of(barato, caro, incompleto)),
            200);

    assertThat(idsDoDestaque(r, "MENOR_VALOR_ANUNCIADO")).containsExactly(incompleto);
    // km: 20.000 (barato) contra 150.000 e 40.000.
    assertThat(idsDoDestaque(r, "MENOR_QUILOMETRAGEM")).containsExactly(barato);
    assertThat(idsDoDestaque(r, "ANO_MAIS_RECENTE")).containsExactly(barato);
    assertThat(idsDoDestaque(r, "MELHOR_ESTADO_CONSERVACAO")).containsExactly(barato);
    assertThat(idsDoDestaque(r, "MANUTENCAO_MAIS_COMPLETA")).containsExactly(barato);
    assertThat(idsDoDestaque(r, "SEM_ACIDENTES")).containsExactly(barato);

    JsonNode raiz = json.readTree(r);
    assertThat(raiz.get("categorias").size()).isEqualTo(10);
    assertThat(raiz.get("categorias").get(0).get("nome").asString()).isEqualTo("Identificação");
  }

  @Test
  void informacaoAusenteApareceNulaENuncaViraVantagem() throws Exception {
    // Só um dos dois informou o estado de conservação: não há comparação possível.
    String r =
        enviar("/api/comparador/destaques", Map.of("veiculoIds", List.of(barato, incompleto)), 200);
    assertThat(idsDoDestaque(r, "MELHOR_ESTADO_CONSERVACAO")).isEmpty();
    assertThat(idsDoDestaque(r, "SEM_ACIDENTES")).isEmpty();

    for (JsonNode cat : json.readTree(r).get("categorias")) {
      if (cat.get("nome").asString().equals("Conservação")) {
        JsonNode celulas = cat.get("criterios").get(0).get("valores");
        assertThat(celulas.get(0).get("valor").asString()).isEqualTo("EXCELENTE");
        assertThat(celulas.get(1).get("valor").isNull()).isTrue(); // "Não informado"
      }
    }
  }

  @Test
  void empateNoDestaqueDestacaTodos() throws Exception {
    String outro = criar(veiculo("Honda", "Fit", ANO - 2, 100000));
    String r =
        enviar("/api/comparador/destaques", Map.of("veiculoIds", List.of(barato, outro)), 200);
    assertThat(idsDoDestaque(r, "MENOR_VALOR_ANUNCIADO")).containsExactlyInAnyOrder(barato, outro);
  }

  // ---------- pontuação ----------

  @Test
  void pontuacaoPadraoTemRankingContribuicoesENaoInformados() throws Exception {
    String r =
        enviar(
            "/api/comparador/pontuacao",
            Map.of("veiculoIds", List.of(caro, incompleto, barato), "modo", "PADRAO"),
            200);
    JsonNode raiz = json.readTree(r);
    assertThat(raiz.get("modo").asString()).isEqualTo("PADRAO");
    assertThat(raiz.get("pesos").get("DOCUMENTACAO").asDouble()).isEqualTo(20.0);

    JsonNode melhor = raiz.get("ranking").get(0);
    assertThat(melhor.get("veiculoId").asString()).isEqualTo(barato);
    assertThat(melhor.get("posicao").asInt()).isEqualTo(1);
    // FIPE 105.000 x anunciado 100.000 = -4,76% => abaixo => 100; tudo máximo => nota 100.
    assertThat(melhor.get("nota").asDouble()).isEqualTo(100.0);
    assertThat(melhor.get("criterios").size()).isEqualTo(8);

    JsonNode semDados = ranking(r, incompleto);
    assertThat(semDados.get("naoInformados").size()).isGreaterThan(0);
    JsonNode doc = semDados.get("criterios").get(0);
    assertThat(doc.get("chave").asString()).isEqualTo("DOCUMENTACAO");
    assertThat(doc.get("avaliado").asBoolean()).isFalse();
    assertThat(doc.get("contribuicao").isNull()).isTrue();

    // A soma das contribuições é a nota.
    double soma = 0;
    for (JsonNode c : melhor.get("criterios")) {
      soma += c.get("contribuicao").asDouble();
    }
    assertThat(soma).isEqualTo(melhor.get("nota").asDouble());
  }

  @Test
  void pontuacaoPersonalizadaDevolveOsPesosNormalizados() throws Exception {
    String r =
        enviar(
            "/api/comparador/pontuacao",
            mapa(
                "veiculoIds", List.of(barato, caro),
                "modo", "PERSONALIZADO",
                "pesos", Map.of("DOCUMENTACAO", 3, "ESTADO_CONSERVACAO", 1)),
            200);
    JsonNode pesos = json.readTree(r).get("pesos");
    assertThat(pesos.get("DOCUMENTACAO").asDouble()).isEqualTo(75.0);
    assertThat(pesos.get("ESTADO_CONSERVACAO").asDouble()).isEqualTo(25.0);
    assertThat(pesos.get("ANO").asDouble()).isEqualTo(0.0);
    // caro: documentação com pendências (50) x3 + conservação ruim (0) x1 => 37,5
    assertThat(ranking(r, caro).get("nota").asDouble()).isEqualTo(37.5);
    assertThat(ranking(r, barato).get("nota").asDouble()).isEqualTo(100.0);
  }

  @Test
  void pesosInvalidosSaoRecusados() throws Exception {
    enviar(
        "/api/comparador/pontuacao",
        mapa("veiculoIds", List.of(barato, caro), "modo", "PERSONALIZADO"),
        400);
    enviar(
        "/api/comparador/pontuacao",
        mapa(
            "veiculoIds",
            List.of(barato, caro),
            "modo",
            "PERSONALIZADO",
            "pesos",
            Map.of("COR", 1)),
        400);
    enviar(
        "/api/comparador/pontuacao",
        mapa(
            "veiculoIds",
            List.of(barato, caro),
            "modo",
            "PERSONALIZADO",
            "pesos",
            Map.of("ANO", -1)),
        400);
    enviar(
        "/api/comparador/pontuacao",
        mapa(
            "veiculoIds",
            List.of(barato, caro),
            "modo",
            "PERSONALIZADO",
            "pesos",
            Map.of("ANO", 0)),
        400);
  }

  @Test
  void dadosDoFinanceiroNaoEntramNaPontuacao() throws Exception {
    String antes =
        enviar("/api/comparador/pontuacao", Map.of("veiculoIds", List.of(barato, caro)), 200);

    String instituicao =
        id(enviar("/api/instituicoes", Map.of("nome", "Banco Alfa", "tipo", "Banco"), 201));
    Map<String, Object> proposta =
        mapa(
            "tipo", "PROPOSTA",
            "instituicaoId", instituicao,
            "veiculoId", barato,
            "valorVeiculo", 100000,
            "valorEntrada", 50000,
            "valorFinanciado", 50000,
            "quantidadeParcelas", 12,
            "valorParcela", 4500);
    enviar("/api/registros-financeiros", proposta, 201);

    String depois =
        enviar("/api/comparador/pontuacao", Map.of("veiculoIds", List.of(barato, caro)), 200);
    assertThat(json.readTree(depois)).isEqualTo(json.readTree(antes));
  }

  // ---------- comparações salvas ----------

  @Test
  void salvaListaEBuscaComparacoes() throws Exception {
    String cid =
        id(
            enviar(
                "/api/comparacoes-veiculos",
                mapa(
                    "nome", "Civic x Corolla",
                    "tipo", "PONTUACAO",
                    "veiculoIds", List.of(barato, caro)),
                201));
    String did =
        id(
            enviar(
                "/api/comparacoes-veiculos",
                mapa(
                    "nome",
                    "Lado a lado",
                    "tipo",
                    "DESTAQUES",
                    "veiculoIds",
                    List.of(barato, caro)),
                201));

    mvc.perform(get("/api/comparacoes-veiculos"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2))
        .andExpect(jsonPath("$[0].quantidadeVeiculos").value(2));
    mvc.perform(get("/api/comparacoes-veiculos/" + cid))
        .andExpect(jsonPath("$.nome").value("Civic x Corolla"))
        .andExpect(jsonPath("$.tipo").value("PONTUACAO"))
        .andExpect(jsonPath("$.pesos.DOCUMENTACAO").value(20.0))
        .andExpect(jsonPath("$.resultado.ranking.length()").value(2));
    mvc.perform(get("/api/comparacoes-veiculos/" + did))
        .andExpect(jsonPath("$.tipo").value("DESTAQUES"))
        .andExpect(jsonPath("$.resultado.categorias.length()").value(10));
    mvc.perform(get("/api/comparacoes-veiculos/" + INEXISTENTE)).andExpect(status().isNotFound());
    enviar(
        "/api/comparacoes-veiculos",
        mapa("nome", " ", "tipo", "DESTAQUES", "veiculoIds", List.of(barato, caro)),
        400);
    enviar(
        "/api/comparacoes-veiculos", mapa("nome", "x", "veiculoIds", List.of(barato, caro)), 400);
    enviar(
        "/api/comparacoes-veiculos",
        mapa("nome", "x", "tipo", "DESTAQUES", "veiculoIds", List.of(barato)),
        400);
  }

  @Test
  void comparacaoSalvaNaoMudaQuandoOVeiculoEEditadoOuExcluido() throws Exception {
    String cid =
        id(
            enviar(
                "/api/comparacoes-veiculos",
                mapa(
                    "nome",
                    "Foto do momento",
                    "tipo",
                    "PONTUACAO",
                    "veiculoIds",
                    List.of(barato, caro)),
                201));
    String antes =
        mvc.perform(get("/api/comparacoes-veiculos/" + cid))
            .andReturn()
            .getResponse()
            .getContentAsString();

    Map<String, Object> edicao = veiculo("Honda", "Civic", ANO - 2, 100000);
    edicao.putAll(
        mapa("estadoConservacao", "RUIM", "documentacao", "IRREGULAR", "valorAnunciado", 90000));
    mvc.perform(
            put("/api/veiculos/" + barato)
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(edicao)))
        .andExpect(status().isOk());

    String depois =
        mvc.perform(get("/api/comparacoes-veiculos/" + cid))
            .andReturn()
            .getResponse()
            .getContentAsString();
    assertThat(json.readTree(depois).get("resultado"))
        .isEqualTo(json.readTree(antes).get("resultado"));

    // Uma nova comparação ao vivo já reflete a edição.
    String aoVivo =
        enviar("/api/comparador/pontuacao", Map.of("veiculoIds", List.of(barato, caro)), 200);
    assertThat(ranking(aoVivo, barato).get("nota").asDouble()).isNotEqualTo(100.0);

    // Excluir o veículo não apaga a comparação salva.
    mvc.perform(delete("/api/veiculos/" + barato)).andExpect(status().isNoContent());
    mvc.perform(get("/api/comparacoes-veiculos/" + cid))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.resultado.ranking.length()").value(2));
  }

  @Test
  void excluirComparacaoNaoExcluiVeiculos() throws Exception {
    String cid =
        id(
            enviar(
                "/api/comparacoes-veiculos",
                mapa(
                    "nome",
                    "Descartável",
                    "tipo",
                    "DESTAQUES",
                    "veiculoIds",
                    List.of(barato, caro)),
                201));
    mvc.perform(delete("/api/comparacoes-veiculos/" + cid)).andExpect(status().isNoContent());
    mvc.perform(get("/api/comparacoes-veiculos/" + cid)).andExpect(status().isNotFound());
    mvc.perform(delete("/api/comparacoes-veiculos/" + cid)).andExpect(status().isNotFound());
    mvc.perform(get("/api/veiculos/" + barato)).andExpect(status().isOk());
    mvc.perform(get("/api/veiculos/" + caro)).andExpect(status().isOk());
  }

  @Test
  void comparacaoNaoAlteraOsCadastros() throws Exception {
    String antes =
        mvc.perform(get("/api/veiculos/" + barato)).andReturn().getResponse().getContentAsString();
    enviar("/api/comparador/pontuacao", Map.of("veiculoIds", List.of(barato, caro)), 200);
    enviar("/api/comparador/destaques", Map.of("veiculoIds", List.of(barato, caro)), 200);
    String depois =
        mvc.perform(get("/api/veiculos/" + barato)).andReturn().getResponse().getContentAsString();
    assertThat(json.readTree(depois)).isEqualTo(json.readTree(antes));
  }
}
