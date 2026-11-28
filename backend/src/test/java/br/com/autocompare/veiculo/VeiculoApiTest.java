package br.com.autocompare.veiculo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.autocompare.ApiTestBase;
import br.com.autocompare.historico.HistoricoService;
import br.com.autocompare.historico.OrigemAlteracao;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

class VeiculoApiTest extends ApiTestBase {

  @Autowired HistoricoService historicoService;
  @Autowired VeiculoRepository repositorio;

  private static final byte[] PNG = {
    (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0
  };

  private String criar(Map<String, Object> corpo) throws Exception {
    MvcResult r =
        mvc.perform(
                post("/api/veiculos").contentType(MediaType.APPLICATION_JSON).content(corpo(corpo)))
            .andExpect(status().isCreated())
            .andReturn();
    return json.readTree(r.getResponse().getContentAsString()).get("id").asString();
  }

  // ---------- validação ----------

  @Test
  void cadastroSemOsNoveCamposObrigatoriosEhRecusadoComMensagemPorCampo() throws Exception {
    mvc.perform(post("/api/veiculos").contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").isNotEmpty())
        .andExpect(jsonPath("$.fields.marca").value("Informe a marca."))
        .andExpect(jsonPath("$.fields.modelo").exists())
        .andExpect(jsonPath("$.fields.ano").exists())
        .andExpect(jsonPath("$.fields.cambio").exists())
        .andExpect(jsonPath("$.fields.combustivel").exists())
        .andExpect(jsonPath("$.fields.quilometragem").exists())
        .andExpect(jsonPath("$.fields.cor").exists())
        .andExpect(jsonPath("$.fields.valorAnunciado").exists())
        .andExpect(jsonPath("$.fields.vendedor").exists());
    assertThat(repositorio.count()).isZero();
  }

  @Test
  void cadastroComCampoEmBrancoOuInvalidoEhRecusado() throws Exception {
    Map<String, Object> corpo = veiculo("  ", "Civic", 2020, -5);
    mvc.perform(post("/api/veiculos").contentType(MediaType.APPLICATION_JSON).content(corpo(corpo)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fields.marca").exists())
        .andExpect(jsonPath("$.fields.valorAnunciado").exists());
  }

  @Test
  void valorDeEnumInvalidoDevolve400() throws Exception {
    Map<String, Object> corpo = veiculo("Honda", "Civic", 2020, 100000);
    corpo.put("cambio", "VOADOR");
    mvc.perform(post("/api/veiculos").contentType(MediaType.APPLICATION_JSON).content(corpo(corpo)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").isNotEmpty());
  }

  @Test
  void cadastroValidoDevolveInformacoesAusentesComoNuloEOrigemDosCampos() throws Exception {
    String id = criar(veiculo("Honda", "Civic", 2020, 118900));
    mvc.perform(get("/api/veiculos/" + id))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.marca").value("Honda"))
        .andExpect(jsonPath("$.estado").value("DISPONIVEL"))
        .andExpect(jsonPath("$.valorAnunciado").value(118900.0))
        .andExpect(jsonPath("$.valorDesejado").isEmpty())
        .andExpect(jsonPath("$.estadoConservacao").isEmpty())
        .andExpect(jsonPath("$.quantidadeProprietarios").isEmpty())
        .andExpect(jsonPath("$.observacoes").isEmpty())
        .andExpect(jsonPath("$.fotos").isEmpty())
        .andExpect(jsonPath("$.origens.marca").value("USUARIO"));
  }

  @Test
  void camposObtidosAutomaticamenteFicamMarcadosComoTal() throws Exception {
    Map<String, Object> corpo = veiculo("Honda", "Civic", 2020, 118900);
    corpo.put("linkAnuncio", "https://www.olx.com.br/anuncio-1");
    corpo.put("camposAutomaticos", List.of("marca", "modelo", "valorAnunciado"));
    String id = criar(corpo);
    mvc.perform(get("/api/veiculos/" + id))
        .andExpect(jsonPath("$.origens.marca").value("AUTOMATICO"))
        .andExpect(jsonPath("$.origens.valorAnunciado").value("AUTOMATICO"))
        .andExpect(jsonPath("$.origens.cor").value("USUARIO"))
        .andExpect(jsonPath("$.linkAnuncio").value("https://www.olx.com.br/anuncio-1"));
  }

  @Test
  void importacaoEManualUsamAMesmaValidacao() throws Exception {
    // A importação conclui o cadastro pelo mesmo endpoint, só acrescentando link e campos
    // automáticos.
    Map<String, Object> corpo = new java.util.LinkedHashMap<>();
    corpo.put("linkAnuncio", "https://www.olx.com.br/anuncio-1");
    corpo.put("camposAutomaticos", List.of("marca"));
    corpo.put("marca", "Honda");
    mvc.perform(post("/api/veiculos").contentType(MediaType.APPLICATION_JSON).content(corpo(corpo)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fields.modelo").exists())
        .andExpect(jsonPath("$.fields.vendedor").exists());
  }

  // ---------- estado ----------

  @Test
  void trocaDeEstadoPorEndpointProprioFicaNoHistorico() throws Exception {
    String id = criar(veiculo("Honda", "Civic", 2020, 118900));
    mvc.perform(
            patch("/api/veiculos/" + id + "/estado")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"estado\":\"EM_NEGOCIACAO\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.estado").value("EM_NEGOCIACAO"));

    mvc.perform(get("/api/veiculos/" + id + "/historico"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itens[0].campo").value("Estado"))
        .andExpect(jsonPath("$.itens[0].valorAnterior").value("DISPONIVEL"))
        .andExpect(jsonPath("$.itens[0].novoValor").value("EM_NEGOCIACAO"))
        .andExpect(jsonPath("$.itens[0].origem").value("MANUAL"))
        .andExpect(jsonPath("$.itens[0].ocorridoEm").isNotEmpty());
  }

  @Test
  void estadoInvalidoOuAusenteEhRecusado() throws Exception {
    String id = criar(veiculo("Honda", "Civic", 2020, 118900));
    mvc.perform(
            patch("/api/veiculos/" + id + "/estado")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fields.estado").exists());
    mvc.perform(
            patch("/api/veiculos/" + id + "/estado")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"estado\":\"ABDUZIDO\"}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void trocarParaOMesmoEstadoNaoGeraEvento() throws Exception {
    String id = criar(veiculo("Honda", "Civic", 2020, 118900));
    mvc.perform(
        patch("/api/veiculos/" + id + "/estado")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"estado\":\"DISPONIVEL\"}"));
    mvc.perform(get("/api/veiculos/" + id + "/historico"))
        .andExpect(jsonPath("$.total").value(1)); // só o evento "Cadastro"
  }

  // ---------- listagem ----------

  @Test
  void filtrosCombinadosEOrdenacao() throws Exception {
    criar(veiculo("Honda", "Civic", 2020, 118900));
    criar(veiculo("Honda", "Fit", 2015, 62000));
    criar(veiculo("Toyota", "Corolla", 2021, 135000));
    String vendido = criar(veiculo("Honda", "City", 2019, 90000));
    mvc.perform(
        patch("/api/veiculos/" + vendido + "/estado")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"estado\":\"VENDIDO_INDISPONIVEL\"}"));

    mvc.perform(get("/api/veiculos").param("marca", "honda").param("estado", "DISPONIVEL"))
        .andExpect(jsonPath("$.total").value(2));

    mvc.perform(
            get("/api/veiculos")
                .param("marca", "honda")
                .param("anoMin", "2018")
                .param("precoMax", "100000"))
        .andExpect(jsonPath("$.total").value(1))
        .andExpect(jsonPath("$.itens[0].modelo").value("City"));

    mvc.perform(
            get("/api/veiculos")
                .param("estado", "DISPONIVEL", "VENDIDO_INDISPONIVEL")
                .param("modelo", "ci"))
        .andExpect(jsonPath("$.total").value(2)); // Civic e City

    mvc.perform(get("/api/veiculos").param("sort", "valorAnunciado,asc"))
        .andExpect(jsonPath("$.itens[0].modelo").value("Fit"))
        .andExpect(jsonPath("$.itens[3].modelo").value("Corolla"));
    mvc.perform(get("/api/veiculos").param("sort", "ano,desc"))
        .andExpect(jsonPath("$.itens[0].modelo").value("Corolla"));
    mvc.perform(get("/api/veiculos").param("sort", "quilometragem,desc"))
        .andExpect(status().isOk());
    mvc.perform(get("/api/veiculos").param("sort", "senha,desc"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void listagemEhPaginada() throws Exception {
    for (int i = 0; i < 5; i++) {
      criar(veiculo("Fiat", "Uno " + i, 2010 + i, 20000 + i));
    }
    mvc.perform(get("/api/veiculos").param("size", "2").param("page", "1"))
        .andExpect(jsonPath("$.itens.length()").value(2))
        .andExpect(jsonPath("$.pagina").value(1))
        .andExpect(jsonPath("$.tamanho").value(2))
        .andExpect(jsonPath("$.total").value(5));
  }

  // ---------- edição e histórico ----------

  @Test
  void edicaoGeraUmEventoManualPorCampoAlterado() throws Exception {
    String id = criar(veiculo("Honda", "Civic", 2020, 118900));
    Map<String, Object> novo = veiculo("Honda", "Civic", 2020, 115000);
    novo.put("cor", "Preto");
    novo.put("quantidadeProprietarios", 2);
    mvc.perform(
            put("/api/veiculos/" + id).contentType(MediaType.APPLICATION_JSON).content(corpo(novo)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.cor").value("Preto"));

    MvcResult r =
        mvc.perform(get("/api/veiculos/" + id + "/historico").param("size", "50")).andReturn();
    var itens = json.readTree(r.getResponse().getContentAsString()).get("itens");
    // Cadastro + Valor anunciado + Cor + Proprietários
    assertThat(itens.size()).isEqualTo(4);
    boolean achouValor = false;
    for (var item : itens) {
      if (item.get("campo").asString().equals("Valor anunciado")) {
        achouValor = true;
        assertThat(item.get("valorAnterior").asString()).isEqualTo("118900.00");
        assertThat(item.get("novoValor").asString()).isEqualTo("115000.00");
        assertThat(item.get("origem").asString()).isEqualTo("MANUAL");
      }
    }
    assertThat(achouValor).isTrue();
  }

  @Test
  void edicaoSemMudancasNaoGeraEventos() throws Exception {
    String id = criar(veiculo("Honda", "Civic", 2020, 118900));
    mvc.perform(
        put("/api/veiculos/" + id)
            .contentType(MediaType.APPLICATION_JSON)
            .content(corpo(veiculo("Honda", "Civic", 2020, 118900.00))));
    mvc.perform(get("/api/veiculos/" + id + "/historico")).andExpect(jsonPath("$.total").value(1));
  }

  @Test
  void editarUmCampoAutomaticoPassaAOrigemParaOUsuario() throws Exception {
    Map<String, Object> corpo = veiculo("Honda", "Civic", 2020, 118900);
    corpo.put("camposAutomaticos", List.of("valorAnunciado", "marca"));
    String id = criar(corpo);
    mvc.perform(
        put("/api/veiculos/" + id)
            .contentType(MediaType.APPLICATION_JSON)
            .content(corpo(veiculo("Honda", "Civic", 2020, 110000))));
    mvc.perform(get("/api/veiculos/" + id))
        .andExpect(jsonPath("$.origens.valorAnunciado").value("USUARIO"))
        .andExpect(jsonPath("$.origens.marca").value("AUTOMATICO"));
  }

  @Test
  void historicoGeralFiltraPorOrigemDataEVeiculo() throws Exception {
    String a = criar(veiculo("Honda", "Civic", 2020, 118900));
    String b = criar(veiculo("Toyota", "Corolla", 2021, 135000));
    Veiculo veiculoA = repositorio.findById(UUID.fromString(a)).orElseThrow();
    historicoService.registrar(veiculoA, "Valor FIPE", "100.00", "110.00", OrigemAlteracao.BOT);

    mvc.perform(get("/api/historico")).andExpect(jsonPath("$.total").value(3));
    mvc.perform(get("/api/historico").param("origem", "BOT"))
        .andExpect(jsonPath("$.total").value(1))
        .andExpect(jsonPath("$.itens[0].campo").value("Valor FIPE"))
        .andExpect(jsonPath("$.itens[0].veiculo").value("Honda Civic 2020"))
        .andExpect(jsonPath("$.itens[0].origem").value("BOT"));
    mvc.perform(get("/api/historico").param("veiculoId", b))
        .andExpect(jsonPath("$.total").value(1));
    mvc.perform(get("/api/historico").param("veiculoId", a).param("origem", "MANUAL"))
        .andExpect(jsonPath("$.total").value(1));
    String hoje = java.time.LocalDate.now().toString();
    mvc.perform(get("/api/historico").param("de", hoje).param("ate", hoje))
        .andExpect(jsonPath("$.total").value(3));
    mvc.perform(get("/api/historico").param("de", "2999-01-01"))
        .andExpect(jsonPath("$.total").value(0));
    mvc.perform(get("/api/historico").param("de", "2020-01-02").param("ate", "2020-01-01"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void historicoIndividualDeVeiculoInexistenteDevolve404() throws Exception {
    mvc.perform(get("/api/veiculos/" + UUID.randomUUID() + "/historico"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.message").isNotEmpty());
  }

  // ---------- exclusão ----------

  @Test
  void excluirVeiculoMantemOHistoricoEApagaAsFotos() throws Exception {
    String id = criar(veiculo("Honda", "Civic", 2020, 118900));
    mvc.perform(
            multipart("/api/veiculos/" + id + "/fotos")
                .file(new MockMultipartFile("arquivos", "frente.png", "image/png", PNG)))
        .andExpect(status().isCreated());

    mvc.perform(delete("/api/veiculos/" + id)).andExpect(status().isNoContent());
    mvc.perform(get("/api/veiculos/" + id)).andExpect(status().isNotFound());
    mvc.perform(get("/api/historico").param("size", "50"))
        .andExpect(jsonPath("$.itens[0].veiculo").value("Honda Civic 2020"));
    assertThat(jdbc.queryForObject("select count(*) from foto", Integer.class)).isZero();
  }

  // ---------- fotos ----------

  @Test
  void enviaListaBaixaERemoveFotos() throws Exception {
    String id = criar(veiculo("Honda", "Civic", 2020, 118900));
    MvcResult enviado =
        mvc.perform(
                multipart("/api/veiculos/" + id + "/fotos")
                    .file(new MockMultipartFile("arquivos", "frente.png", "image/png", PNG))
                    .file(new MockMultipartFile("arquivos", "lado.png", "image/png", PNG)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].tipoConteudo").value("image/png"))
            .andExpect(jsonPath("$[0].origem").value("USUARIO"))
            .andReturn();
    String fotoId =
        json.readTree(enviado.getResponse().getContentAsString()).get(0).get("id").asString();

    mvc.perform(get("/api/veiculos/" + id + "/fotos")).andExpect(jsonPath("$.length()").value(2));
    mvc.perform(get("/api/veiculos/" + id)).andExpect(jsonPath("$.fotos.length()").value(2));
    mvc.perform(get("/api/fotos/" + fotoId))
        .andExpect(status().isOk())
        .andExpect(content().contentType("image/png"))
        .andExpect(content().bytes(PNG));

    mvc.perform(delete("/api/veiculos/" + id + "/fotos/" + fotoId))
        .andExpect(status().isNoContent());
    mvc.perform(get("/api/veiculos/" + id + "/fotos")).andExpect(jsonPath("$.length()").value(1));
    mvc.perform(get("/api/fotos/" + fotoId)).andExpect(status().isNotFound());
  }

  @Test
  void recusaArquivoQueNaoEhJpgPngOuWebP() throws Exception {
    String id = criar(veiculo("Honda", "Civic", 2020, 118900));
    mvc.perform(
            multipart("/api/veiculos/" + id + "/fotos")
                .file(
                    new MockMultipartFile(
                        "arquivos", "doc.png", "image/png", "nao sou imagem".getBytes())))
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.message").value(org.hamcrest.Matchers.containsString("JPG, PNG ou WebP")));
    mvc.perform(get("/api/veiculos/" + id + "/fotos")).andExpect(jsonPath("$.length()").value(0));
  }

  @Test
  void recusaFotoComMaisDeDezMegabytes() throws Exception {
    String id = criar(veiculo("Honda", "Civic", 2020, 118900));
    byte[] grande = new byte[10 * 1024 * 1024 + 1];
    System.arraycopy(PNG, 0, grande, 0, PNG.length);
    mvc.perform(
            multipart("/api/veiculos/" + id + "/fotos")
                .file(new MockMultipartFile("arquivos", "grande.png", "image/png", grande)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("10 MB")));
  }

  @Test
  void cadastroNaoExigeFotos() throws Exception {
    String id = criar(veiculo("Honda", "Civic", 2020, 118900));
    mvc.perform(get("/api/veiculos/" + id + "/fotos")).andExpect(jsonPath("$.length()").value(0));
  }

  @Test
  void idInvalidoDevolve400EInexistenteDevolve404() throws Exception {
    mvc.perform(get("/api/veiculos/abc")).andExpect(status().isBadRequest());
    mvc.perform(get("/api/veiculos/" + UUID.randomUUID())).andExpect(status().isNotFound());
    mvc.perform(delete("/api/veiculos/" + UUID.randomUUID())).andExpect(status().isNotFound());
  }
}
