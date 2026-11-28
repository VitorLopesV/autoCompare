package br.com.autocompare.importacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.autocompare.ApiTestBase;
import br.com.autocompare.veiculo.VeiculoRepository;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

class ImportacaoApiTest extends ApiTestBase {

  static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
  static final String URL_OLX = "https://sp.olx.com.br/veiculos/honda-civic-123";

  @Autowired VeiculoRepository repositorio;

  static String html(String arquivo) throws IOException {
    return Files.readString(
        Path.of("src/test/resources/anuncios/" + arquivo), StandardCharsets.UTF_8);
  }

  private MvcResult importar(String url) throws Exception {
    return mvc.perform(
            post("/api/importacoes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("url", url))))
        .andReturn();
  }

  @Test
  void devolveRascunhoSemSalvarOVeiculo() throws Exception {
    when(baixadorDePagina.baixar(URL_OLX))
        .thenReturn(new RespostaPagina(200, html("olx-civic.html")));
    when(baixadorDeImagens.baixar(anyString())).thenReturn(PNG);

    mvc.perform(
            post("/api/importacoes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("url", URL_OLX))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.rascunho.marca").value("Honda"))
        .andExpect(jsonPath("$.rascunho.modelo").value("Civic"))
        .andExpect(jsonPath("$.rascunho.ano").value(2020))
        .andExpect(jsonPath("$.rascunho.valorAnunciado").value(118900.0))
        .andExpect(jsonPath("$.rascunho.linkAnuncio").value(URL_OLX))
        .andExpect(
            jsonPath("$.camposAutomaticos")
                .value(org.hamcrest.Matchers.hasItems("marca", "modelo", "valorAnunciado")))
        .andExpect(jsonPath("$.fotos.length()").value(2))
        .andExpect(jsonPath("$.fotos[0].token").isNotEmpty())
        .andExpect(jsonPath("$.avisos.length()").value(0));

    assertThat(repositorio.count()).isZero();
  }

  @Test
  void fotoDoRascunhoPodeSerVistaAntesDeSalvar() throws Exception {
    when(baixadorDePagina.baixar(URL_OLX))
        .thenReturn(new RespostaPagina(200, html("olx-civic.html")));
    when(baixadorDeImagens.baixar(anyString())).thenReturn(PNG);
    MvcResult r = importar(URL_OLX);
    String token =
        json.readTree(r.getResponse().getContentAsString())
            .get("fotos")
            .get(0)
            .get("token")
            .asString();

    mvc.perform(get("/api/importacoes/fotos/" + token))
        .andExpect(status().isOk())
        .andExpect(content().contentType("image/png"))
        .andExpect(content().bytes(PNG));
    mvc.perform(get("/api/importacoes/fotos/../../etc/passwd"))
        .andExpect(status().is4xxClientError());
    mvc.perform(get("/api/importacoes/fotos/nao-existe.png")).andExpect(status().isNotFound());
  }

  @Test
  void concluirOCadastroUsaOMesmoEndpointEAsMesmasValidacoes() throws Exception {
    when(baixadorDePagina.baixar(URL_OLX))
        .thenReturn(new RespostaPagina(200, html("olx-civic.html")));
    when(baixadorDeImagens.baixar(anyString())).thenReturn(PNG);
    var raiz = json.readTree(importar(URL_OLX).getResponse().getContentAsString());

    Map<String, Object> cadastro = new LinkedHashMap<>();
    raiz.get("rascunho")
        .properties()
        .forEach(
            e ->
                cadastro.put(
                    e.getKey(),
                    e.getValue().isNull()
                        ? null
                        : e.getValue().isNumber()
                            ? e.getValue().numberValue()
                            : e.getValue().asString()));
    cadastro.put("camposAutomaticos", json.convertValue(raiz.get("camposAutomaticos"), List.class));
    cadastro.put("fotosImportadas", List.of(raiz.get("fotos").get(0).get("token").asString()));

    mvc.perform(
            post("/api/veiculos").contentType(MediaType.APPLICATION_JSON).content(corpo(cadastro)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.linkAnuncio").value(URL_OLX))
        .andExpect(jsonPath("$.origens.marca").value("AUTOMATICO"))
        .andExpect(jsonPath("$.origens.valorAnunciado").value("AUTOMATICO"))
        .andExpect(jsonPath("$.fotos.length()").value(1))
        .andExpect(jsonPath("$.fotos[0].origem").value("AUTOMATICO"));

    // Sem um campo obrigatório, a mesma validação do cadastro manual recusa.
    cadastro.remove("cor");
    cadastro.put("cor", " ");
    mvc.perform(
            post("/api/veiculos").contentType(MediaType.APPLICATION_JSON).content(corpo(cadastro)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fields.cor").exists());
  }

  @Test
  void camposFaltandoNoAnuncioViramAvisoEFicamVazios() throws Exception {
    String url = "https://www.olx.com.br/veiculos/fiat-uno";
    when(baixadorDePagina.baixar(url))
        .thenReturn(new RespostaPagina(200, html("olx-parcial.html")));

    mvc.perform(
            post("/api/importacoes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("url", url))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.rascunho.marca").value("Fiat"))
        .andExpect(jsonPath("$.rascunho.cor").isEmpty())
        .andExpect(jsonPath("$.rascunho.ano").isEmpty())
        .andExpect(jsonPath("$.fotos.length()").value(0))
        .andExpect(
            jsonPath("$.avisos[0]")
                .value(org.hamcrest.Matchers.containsString("Preencha manualmente")));
  }

  @Test
  void fotosQueNaoPodemSerBaixadasNaoImpedemAImportacao() throws Exception {
    when(baixadorDePagina.baixar(URL_OLX))
        .thenReturn(new RespostaPagina(200, html("olx-civic.html")));
    when(baixadorDeImagens.baixar(anyString())).thenReturn(null);
    mvc.perform(
            post("/api/importacoes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("url", URL_OLX))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.fotos.length()").value(0))
        .andExpect(jsonPath("$.avisos[0]").value(org.hamcrest.Matchers.containsString("fotos")));
  }

  @Test
  void falhaNaExtracaoDevolve422ComMensagemClara() throws Exception {
    // Site não suportado
    MvcResult r = importar("https://www.sitequalquer.com/carro/1");
    assertThat(r.getResponse().getStatus()).isEqualTo(422);
    assertThat(r.getResponse().getContentAsString(StandardCharsets.UTF_8))
        .contains("não é suportado");

    // Endereço da rede local não passa de "plataforma não suportada" (nada é baixado)
    assertThat(importar("http://localhost:8080/api/veiculos").getResponse().getStatus())
        .isEqualTo(422);

    // Página que não tem dados de veículo
    when(baixadorDePagina.baixar("https://www.olx.com.br/vazio"))
        .thenReturn(new RespostaPagina(200, "<html><body><p>Olá</p></body></html>"));
    assertThat(importar("https://www.olx.com.br/vazio").getResponse().getStatus()).isEqualTo(422);

    // Anúncio removido
    when(baixadorDePagina.baixar("https://www.olx.com.br/removido"))
        .thenReturn(new RespostaPagina(404, ""));
    MvcResult removido = importar("https://www.olx.com.br/removido");
    assertThat(removido.getResponse().getStatus()).isEqualTo(422);
    assertThat(json.readTree(removido.getResponse().getContentAsString()).get("message").asString())
        .isNotBlank();

    // Bloqueio da plataforma
    when(baixadorDePagina.baixar("https://www.olx.com.br/bloqueado"))
        .thenReturn(new RespostaPagina(403, ""));
    assertThat(importar("https://www.olx.com.br/bloqueado").getResponse().getStatus())
        .isEqualTo(422);

    // Rede fora do ar
    when(baixadorDePagina.baixar("https://www.olx.com.br/offline"))
        .thenThrow(new FalhaDeAcessoException("timeout", null));
    assertThat(importar("https://www.olx.com.br/offline").getResponse().getStatus()).isEqualTo(422);
  }

  @Test
  void linkInvalidoDevolve400() throws Exception {
    assertThat(importar("isso nao e um link").getResponse().getStatus()).isEqualTo(400);
    assertThat(importar("ftp://www.olx.com.br/a").getResponse().getStatus()).isEqualTo(400);
    mvc.perform(post("/api/importacoes").contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fields.url").exists());
  }
}
