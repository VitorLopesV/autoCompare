package br.com.autocompare.financeiro;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.autocompare.ApiTestBase;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

public class FinanceiroApiTest extends ApiTestBase {

  // ---------- helpers ----------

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

  private String criarInstituicao(String nome) throws Exception {
    return id(enviar("/api/instituicoes", Map.of("nome", nome, "tipo", "Banco"), 201));
  }

  private String criarVeiculo(String marca, String modelo) throws Exception {
    return id(enviar("/api/veiculos", veiculo(marca, modelo, 2020, 100000), 201));
  }

  public static Map<String, Object> simulacao(
      double veiculo, double entrada, double taxa, int parcelas) {
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("tipo", "SIMULACAO");
    m.put("valorVeiculo", veiculo);
    m.put("valorEntrada", entrada);
    m.put("taxaJurosMensal", taxa);
    m.put("quantidadeParcelas", parcelas);
    return m;
  }

  public static Map<String, Object> proposta(
      String instituicaoId,
      double veiculo,
      double entrada,
      double financiado,
      int parcelas,
      double parcela) {
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("tipo", "PROPOSTA");
    m.put("instituicaoId", instituicaoId);
    m.put("valorVeiculo", veiculo);
    m.put("valorEntrada", entrada);
    m.put("valorFinanciado", financiado);
    m.put("quantidadeParcelas", parcelas);
    m.put("valorParcela", parcela);
    return m;
  }

  // ---------- instituições ----------

  @Test
  void crudDeInstituicoes() throws Exception {
    String id = criarInstituicao("Banco Alfa");
    enviar(
        "/api/instituicoes",
        Map.of("nome", "Cooperativa Beta", "tipo", "Cooperativa", "observacoes", "Taxas menores"),
        201);

    mvc.perform(get("/api/instituicoes"))
        .andExpect(jsonPath("$.length()").value(2))
        .andExpect(jsonPath("$[0].nome").value("Banco Alfa")) // ordem alfabética
        .andExpect(jsonPath("$[1].observacoes").value("Taxas menores"));

    mvc.perform(
            put("/api/instituicoes/" + id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("nome", "Banco Alfa S.A.", "tipo", "Banco digital"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.nome").value("Banco Alfa S.A."))
        .andExpect(jsonPath("$.tipo").value("Banco digital"));
    mvc.perform(get("/api/instituicoes/" + id))
        .andExpect(jsonPath("$.nome").value("Banco Alfa S.A."));
    mvc.perform(get("/api/instituicoes/" + UUID.randomUUID())).andExpect(status().isNotFound());
  }

  @Test
  void instituicaoExigeNome() throws Exception {
    mvc.perform(
            post("/api/instituicoes")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"tipo\":\"Banco\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fields.nome").exists());
  }

  // ---------- simulação ----------

  @Test
  void simulacaoDevolveResultadosCalculadosEmCalculado() throws Exception {
    String r = enviar("/api/registros-financeiros", simulacao(100000, 20000, 1.49, 48), 201);
    var no = json.readTree(r);

    assertThat(no.get("tipo").asString()).isEqualTo("SIMULACAO");
    assertThat(no.get("status").isNull()).isTrue();
    assertThat(no.get("valorFinanciado").isNull()).isTrue(); // informado: não há
    assertThat(no.get("valorParcela").isNull()).isTrue();
    assertThat(no.get("calculado").get("valorFinanciado").decimalValue())
        .isEqualByComparingTo("80000.00");
    assertThat(no.get("calculado").get("valorParcela").decimalValue())
        .isEqualByComparingTo("2344.99");
    assertThat(no.get("calculado").get("totalParcelas").decimalValue())
        .isEqualByComparingTo("112559.52");
    assertThat(no.get("calculado").get("totalDesembolsado").decimalValue())
        .isEqualByComparingTo("132559.52");
    assertThat(no.get("calculado").get("totalJuros").decimalValue())
        .isEqualByComparingTo("32559.52");
  }

  @Test
  void simulacaoExigeOsQuatroCamposObrigatorios() throws Exception {
    mvc.perform(
            post("/api/registros-financeiros")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"tipo\":\"SIMULACAO\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fields.valorVeiculo").exists())
        .andExpect(jsonPath("$.fields.valorEntrada").exists())
        .andExpect(jsonPath("$.fields.quantidadeParcelas").exists())
        .andExpect(jsonPath("$.fields.taxaJurosMensal").exists());
  }

  @Test
  void simulacaoNaoAceitaStatusNemValoresDeProposta() throws Exception {
    Map<String, Object> corpo = simulacao(100000, 20000, 1.49, 48);
    corpo.put("status", "APROVADA");
    corpo.put("valorFinanciado", 80000);
    corpo.put("valorParcela", 2000);
    mvc.perform(
            post("/api/registros-financeiros")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(corpo)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fields.status").exists())
        .andExpect(jsonPath("$.fields.valorFinanciado").exists())
        .andExpect(jsonPath("$.fields.valorParcela").exists());
  }

  @Test
  void entradaPrecisaSerMenorQueOValorDoVeiculo() throws Exception {
    mvc.perform(
            post("/api/registros-financeiros")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(simulacao(100000, 100000, 1.49, 48))))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fields.valorEntrada").exists());
  }

  // ---------- proposta ----------

  @Test
  void propostaPreservaOsValoresInformadosExatamente() throws Exception {
    String banco = criarInstituicao("Banco Alfa");
    // Valores "estranhos" de propósito: o sistema não pode corrigir nem recalcular nada.
    Map<String, Object> corpo = proposta(banco, 100000, 15000, 87500.55, 36, 3333.33);
    corpo.put("taxaJurosMensal", 1.234567);
    String id = id(enviar("/api/registros-financeiros", corpo, 201));

    mvc.perform(get("/api/registros-financeiros/" + id))
        .andExpect(jsonPath("$.tipo").value("PROPOSTA"))
        .andExpect(jsonPath("$.status").value("EM_ANALISE"))
        .andExpect(jsonPath("$.valorFinanciado").value(87500.55))
        .andExpect(jsonPath("$.valorParcela").value(3333.33))
        .andExpect(jsonPath("$.valorEntrada").value(15000.0))
        .andExpect(jsonPath("$.taxaJurosMensal").value(1.234567))
        .andExpect(jsonPath("$.instituicao.nome").value("Banco Alfa"))
        // derivados ficam separados e calculados a partir dos informados
        .andExpect(jsonPath("$.calculado.totalParcelas").value(119999.88))
        .andExpect(jsonPath("$.calculado.totalJuros").value(32499.33))
        .andExpect(jsonPath("$.calculado.valorParcela").isEmpty());

    // Editar e ler de novo: nada é recalculado ou substituído.
    Map<String, Object> editada = proposta(banco, 100000, 15000, 87500.55, 36, 3333.33);
    editada.put("observacoes", "Taxa promocional");
    mvc.perform(
            put("/api/registros-financeiros/" + id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(editada)))
        .andExpect(jsonPath("$.valorFinanciado").value(87500.55))
        .andExpect(jsonPath("$.valorParcela").value(3333.33))
        .andExpect(jsonPath("$.observacoes").value("Taxa promocional"));
  }

  @Test
  void propostaExigeInstituicaoFinanciadoEParcela() throws Exception {
    mvc.perform(
            post("/api/registros-financeiros")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    corpo(
                        Map.of(
                            "tipo",
                            "PROPOSTA",
                            "valorVeiculo",
                            100000,
                            "valorEntrada",
                            10000,
                            "quantidadeParcelas",
                            36))))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fields.instituicaoId").exists())
        .andExpect(jsonPath("$.fields.valorFinanciado").exists())
        .andExpect(jsonPath("$.fields.valorParcela").exists());
  }

  @Test
  void instituicaoOuVeiculoInexistentesSaoRecusados() throws Exception {
    Map<String, Object> corpo =
        proposta(UUID.randomUUID().toString(), 100000, 15000, 85000, 36, 3000);
    mvc.perform(
            post("/api/registros-financeiros")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(corpo)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fields.instituicaoId").exists());
    Map<String, Object> sim = simulacao(100000, 20000, 1.49, 48);
    sim.put("veiculoId", UUID.randomUUID().toString());
    mvc.perform(
            post("/api/registros-financeiros")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(sim)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fields.veiculoId").exists());
  }

  // ---------- status ----------

  @Test
  void statusSoMudaEmPropostas() throws Exception {
    String banco = criarInstituicao("Banco Alfa");
    String proposta =
        id(
            enviar(
                "/api/registros-financeiros",
                proposta(banco, 100000, 15000, 85000, 36, 3000),
                201));
    String simulacao =
        id(enviar("/api/registros-financeiros", simulacao(100000, 20000, 1.49, 48), 201));

    mvc.perform(
            patch("/api/registros-financeiros/" + proposta + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"APROVADA\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("APROVADA"));

    mvc.perform(
            patch("/api/registros-financeiros/" + simulacao + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"APROVADA\"}"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.message").isNotEmpty());

    mvc.perform(
            patch("/api/registros-financeiros/" + proposta + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"TALVEZ\"}"))
        .andExpect(status().isBadRequest());
  }

  // ---------- duplicar e excluir ----------

  @Test
  void duplicacaoGeraRegistroIndependente() throws Exception {
    String banco = criarInstituicao("Banco Alfa");
    String original =
        id(
            enviar(
                "/api/registros-financeiros",
                proposta(banco, 100000, 15000, 85000, 36, 3000),
                201));
    mvc.perform(
        patch("/api/registros-financeiros/" + original + "/status")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"status\":\"RECUSADA\"}"));

    String copia =
        id(enviar("/api/registros-financeiros/" + original + "/duplicar", Map.of(), 201));
    assertThat(copia).isNotEqualTo(original);

    mvc.perform(get("/api/registros-financeiros/" + copia))
        .andExpect(jsonPath("$.valorParcela").value(3000.0))
        .andExpect(jsonPath("$.instituicao.nome").value("Banco Alfa"))
        .andExpect(jsonPath("$.status").value("EM_ANALISE"));

    // Mexer na cópia não afeta o original.
    mvc.perform(
        patch("/api/registros-financeiros/" + copia + "/status")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"status\":\"APROVADA\"}"));
    mvc.perform(delete("/api/registros-financeiros/" + copia)).andExpect(status().isNoContent());
    mvc.perform(get("/api/registros-financeiros/" + original))
        .andExpect(jsonPath("$.status").value("RECUSADA"));
    mvc.perform(get("/api/registros-financeiros/" + copia)).andExpect(status().isNotFound());
  }

  @Test
  void excluirEInexistente() throws Exception {
    mvc.perform(delete("/api/registros-financeiros/" + UUID.randomUUID()))
        .andExpect(status().isNotFound());
  }

  // ---------- vínculo com veículo ----------

  @Test
  void associarTrocarERemoverVeiculoNaoAlteraOsValores() throws Exception {
    String banco = criarInstituicao("Banco Alfa");
    String civic = criarVeiculo("Honda", "Civic");
    String corolla = criarVeiculo("Toyota", "Corolla");
    Map<String, Object> corpo = proposta(banco, 100000, 15000, 85000.10, 36, 3000.55);
    String id = id(enviar("/api/registros-financeiros", corpo, 201)); // criado sem veículo

    String antes =
        mvc.perform(get("/api/registros-financeiros/" + id))
            .andReturn()
            .getResponse()
            .getContentAsString();
    assertThat(json.readTree(antes).get("veiculo").isNull()).isTrue();

    mvc.perform(
            put("/api/registros-financeiros/" + id + "/veiculo")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"veiculoId\":\"" + civic + "\"}"))
        .andExpect(jsonPath("$.veiculo.nome").value("Honda Civic 2020"));
    mvc.perform(
            put("/api/registros-financeiros/" + id + "/veiculo")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"veiculoId\":\"" + corolla + "\"}"))
        .andExpect(jsonPath("$.veiculo.nome").value("Toyota Corolla 2020"));
    String removido =
        mvc.perform(
                put("/api/registros-financeiros/" + id + "/veiculo")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"veiculoId\":null}"))
            .andReturn()
            .getResponse()
            .getContentAsString();

    var a = json.readTree(antes);
    var d = json.readTree(removido);
    assertThat(d.get("veiculo").isNull()).isTrue();
    for (String campo :
        new String[] {
          "valorVeiculo",
          "valorEntrada",
          "valorFinanciado",
          "valorParcela",
          "quantidadeParcelas",
          "status"
        }) {
      assertThat(d.get(campo)).as(campo).isEqualTo(a.get(campo));
    }
    assertThat(d.get("calculado")).isEqualTo(a.get("calculado"));

    mvc.perform(
            put("/api/registros-financeiros/" + id + "/veiculo")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"veiculoId\":\"" + UUID.randomUUID() + "\"}"))
        .andExpect(status().isNotFound());
  }

  @Test
  void excluirVeiculoDesvinculaORegistroSemApaga_lo() throws Exception {
    String civic = criarVeiculo("Honda", "Civic");
    Map<String, Object> sim = simulacao(100000, 20000, 1.49, 48);
    sim.put("veiculoId", civic);
    String id = id(enviar("/api/registros-financeiros", sim, 201));

    mvc.perform(delete("/api/veiculos/" + civic)).andExpect(status().isNoContent());
    mvc.perform(get("/api/registros-financeiros/" + id))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.veiculo").isEmpty())
        .andExpect(jsonPath("$.calculado.valorParcela").value(2344.99));
  }

  // ---------- listagem ----------

  @Test
  void listagemUnicaComFiltrosCombinadosEOrdemPadraoPorCriacao() throws Exception {
    String banco1 = criarInstituicao("Banco Alfa");
    String banco2 = criarInstituicao("Banco Beta");
    String civic = criarVeiculo("Honda", "Civic");

    String s1 = id(enviar("/api/registros-financeiros", simulacao(100000, 20000, 1.49, 48), 201));
    Map<String, Object> p1 = proposta(banco1, 100000, 15000, 85000, 36, 3000);
    p1.put("veiculoId", civic);
    String pa = id(enviar("/api/registros-financeiros", p1, 201));
    String pb =
        id(
            enviar(
                "/api/registros-financeiros",
                proposta(banco2, 100000, 15000, 85000, 48, 2500),
                201));
    mvc.perform(
        patch("/api/registros-financeiros/" + pb + "/status")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"status\":\"APROVADA\"}"));

    // Ordem padrão: mais recente primeiro.
    mvc.perform(get("/api/registros-financeiros"))
        .andExpect(jsonPath("$.total").value(3))
        .andExpect(jsonPath("$.itens[0].id").value(pb))
        .andExpect(jsonPath("$.itens[1].id").value(pa))
        .andExpect(jsonPath("$.itens[2].id").value(s1));

    mvc.perform(get("/api/registros-financeiros").param("tipo", "SIMULACAO"))
        .andExpect(jsonPath("$.total").value(1))
        .andExpect(jsonPath("$.itens[0].id").value(s1));
    mvc.perform(
            get("/api/registros-financeiros")
                .param("tipo", "PROPOSTA")
                .param("instituicaoId", banco2))
        .andExpect(jsonPath("$.total").value(1))
        .andExpect(jsonPath("$.itens[0].id").value(pb));
    mvc.perform(get("/api/registros-financeiros").param("status", "APROVADA"))
        .andExpect(jsonPath("$.total").value(1));
    mvc.perform(get("/api/registros-financeiros").param("veiculoId", civic))
        .andExpect(jsonPath("$.total").value(1))
        .andExpect(jsonPath("$.itens[0].veiculo.nome").value("Honda Civic 2020"));
    mvc.perform(
            get("/api/registros-financeiros")
                .param("tipo", "PROPOSTA")
                .param("status", "EM_ANALISE")
                .param("instituicaoId", banco1))
        .andExpect(jsonPath("$.total").value(1));
    mvc.perform(get("/api/registros-financeiros").param("sort", "valorVeiculo,asc"))
        .andExpect(status().isOk());
    mvc.perform(get("/api/registros-financeiros").param("sort", "x,asc"))
        .andExpect(status().isBadRequest());
    mvc.perform(get("/api/registros-financeiros").param("size", "2"))
        .andExpect(jsonPath("$.itens.length()").value(2))
        .andExpect(jsonPath("$.total").value(3));
  }

  @Test
  void naoEPossivelTrocarOTipoDeUmRegistro() throws Exception {
    String id = id(enviar("/api/registros-financeiros", simulacao(100000, 20000, 1.49, 48), 201));
    String banco = criarInstituicao("Banco Alfa");
    mvc.perform(
            put("/api/registros-financeiros/" + id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(proposta(banco, 100000, 15000, 85000, 36, 3000))))
        .andExpect(status().isConflict());
  }
}
