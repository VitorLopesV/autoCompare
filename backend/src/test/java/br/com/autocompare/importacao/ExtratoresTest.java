package br.com.autocompare.importacao;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.autocompare.veiculo.Cambio;
import br.com.autocompare.veiculo.Combustivel;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/** Extratores lendo páginas de anúncio salvas em src/test/resources/anuncios (sem internet). */
class ExtratoresTest {

  private final JsonMapper json = JsonMapper.builder().build();
  private final OlxExtrator olx = new OlxExtrator(json);
  private final WebmotorsExtrator webmotors = new WebmotorsExtrator(json);
  private final IcarrosExtrator icarros = new IcarrosExtrator(json);
  private final NapistaExtrator napista = new NapistaExtrator(json);

  private static Document pagina(String arquivo, String url) throws IOException {
    String html =
        Files.readString(Path.of("src/test/resources/anuncios/" + arquivo), StandardCharsets.UTF_8);
    return Jsoup.parse(html, url);
  }

  @Test
  void olxLeTodosOsCamposDoAnuncio() throws IOException {
    String url = "https://sp.olx.com.br/veiculos/honda-civic-123";
    Rascunho r = olx.extrair(pagina("olx-civic.html", url), url);

    assertThat(r.marca()).isEqualTo("Honda");
    assertThat(r.modelo()).isEqualTo("Civic");
    assertThat(r.versao()).isEqualTo("EXL 2.0");
    assertThat(r.ano()).isEqualTo(2020);
    assertThat(r.cambio()).isEqualTo(Cambio.AUTOMATICO);
    assertThat(r.combustivel()).isEqualTo(Combustivel.FLEX);
    assertThat(r.quilometragem()).isEqualTo(42000);
    assertThat(r.cor()).isEqualTo("Prata");
    assertThat(r.valorAnunciado()).isEqualByComparingTo("118900.00");
    assertThat(r.vendedor()).isEqualTo("Loja Auto Show");
    assertThat(r.localizacao()).isEqualTo("São Paulo - SP");
    assertThat(r.linkAnuncio()).isEqualTo(url);
    assertThat(r.obrigatoriosAusentes()).isEmpty();
    assertThat(olx.fotos(pagina("olx-civic.html", url)))
        .containsExactly(
            "https://img.olx.com.br/images/1.jpg", "https://img.olx.com.br/images/2.jpg");
  }

  @Test
  void olxLeAPaginaNoFormatoAtualDoSite() throws IOException {
    String url = "https://rj.olx.com.br/autos-e-pecas/carros-vans-e-utilitarios/ford-focus-2017-1";
    Document p = pagina("olx-formato-atual.html", url);
    Rascunho r = olx.extrair(p, url);

    assertThat(r.marca()).isEqualTo("Ford");
    assertThat(r.modelo()).startsWith("Focus");
    assertThat(r.ano()).isEqualTo(2017);
    assertThat(r.quilometragem()).isEqualTo(76000);
    assertThat(r.cambio()).isEqualTo(Cambio.MANUAL);
    assertThat(r.combustivel()).isEqualTo(Combustivel.FLEX);
    assertThat(r.cor()).isEqualTo("Prata");
    assertThat(r.valorAnunciado()).isEqualByComparingTo("62000.00");
    assertThat(r.localizacao()).isEqualTo("Duque de Caxias - RJ");
    assertThat(r.obrigatoriosAusentes()).isEmpty();
    assertThat(olx.fotos(p)).isNotEmpty();
  }

  @Test
  void napistaLeAOfertaEmbutidaNaPagina() throws IOException {
    String url = "https://napista.com.br/anuncios/exemplo";
    Document p = pagina("napista-renegade.html", url);
    Rascunho r = napista.extrair(p, url);

    assertThat(napista.suporta(URI.create(url))).isTrue();
    assertThat(r.marca()).isEqualTo("Jeep");
    assertThat(r.modelo()).isEqualTo("Renegade");
    assertThat(r.versao()).isEqualTo("1.8 Sport Auto");
    assertThat(r.ano()).isEqualTo(2021);
    assertThat(r.quilometragem()).isEqualTo(68000);
    assertThat(r.cambio()).isEqualTo(Cambio.AUTOMATICO);
    assertThat(r.combustivel()).isEqualTo(Combustivel.FLEX);
    assertThat(r.cor()).isEqualTo("Branco");
    assertThat(r.valorAnunciado()).isEqualByComparingTo("74990.00");
    assertThat(r.localizacao()).isEqualTo("Rio de Janeiro - RJ");
    assertThat(r.obrigatoriosAusentes()).isEmpty();
    assertThat(napista.fotos(p)).isNotEmpty();
    assertThat(napista.anuncioRemovido(p)).isFalse();
  }

  @Test
  void webmotorsLeOsDadosEstruturadosJsonLd() throws IOException {
    String url = "https://www.webmotors.com.br/comprar/toyota/corolla/123";
    Document p = pagina("webmotors-corolla.html", url);
    Rascunho r = webmotors.extrair(p, url);

    assertThat(r.marca()).isEqualTo("Toyota");
    assertThat(r.modelo()).isEqualTo("Corolla");
    assertThat(r.versao()).isEqualTo("XEi 2.0");
    assertThat(r.ano()).isEqualTo(2021);
    assertThat(r.quilometragem()).isEqualTo(28000);
    assertThat(r.cambio()).isEqualTo(Cambio.AUTOMATICO);
    assertThat(r.combustivel()).isEqualTo(Combustivel.FLEX);
    assertThat(r.cor()).isEqualTo("Branco");
    assertThat(r.valorAnunciado()).isEqualByComparingTo("135000.00");
    assertThat(r.vendedor()).isEqualTo("Toyota Premium");
    assertThat(r.localizacao()).isEqualTo("Curitiba");
    assertThat(webmotors.fotos(p)).hasSize(2);
  }

  @Test
  void icarrosLeAFichaDoAnuncioEUsaOAnoModelo() throws IOException {
    String url = "https://www.icarros.com.br/comprar/fit/123";
    Document p = pagina("icarros-fit.html", url);
    Rascunho r = icarros.extrair(p, url);

    assertThat(r.marca()).isEqualTo("Honda");
    assertThat(r.modelo()).isEqualTo("Fit");
    assertThat(r.ano()).isEqualTo(2016); // "2015/2016": vale o ano-modelo
    assertThat(r.cambio()).isEqualTo(Cambio.MANUAL);
    assertThat(r.combustivel()).isEqualTo(Combustivel.FLEX); // "Gasolina e Álcool"
    assertThat(r.quilometragem()).isEqualTo(78500);
    assertThat(r.valorAnunciado()).isEqualByComparingTo("62000.00");
    assertThat(r.vendedor()).isEqualTo("Maria Souza");
    assertThat(icarros.fotos(p)).containsExactly("https://img.icarros.com/fit.jpg");
  }

  @Test
  void camposNaoEncontradosFicamNulosENaoSaoInventados() throws IOException {
    String url = "https://www.olx.com.br/veiculos/fiat-uno";
    Rascunho r = olx.extrair(pagina("olx-parcial.html", url), url);

    assertThat(r.marca()).isEqualTo("Fiat");
    assertThat(r.valorAnunciado()).isEqualByComparingTo("18500.00");
    assertThat(r.ano()).isNull();
    assertThat(r.cor()).isNull();
    assertThat(r.vendedor()).isNull();
    assertThat(r.camposEncontrados()).containsExactly("marca", "modelo", "valorAnunciado");
    assertThat(r.obrigatoriosAusentes())
        .contains("ano", "câmbio", "combustível", "quilometragem", "cor", "vendedor ou empresa");
  }

  @Test
  void identificaAnuncioRemovido() throws IOException {
    assertThat(olx.anuncioRemovido(pagina("olx-removido.html", "https://www.olx.com.br/x")))
        .isTrue();
    assertThat(olx.anuncioRemovido(pagina("olx-civic.html", "https://www.olx.com.br/x"))).isFalse();
  }

  @Test
  void cadaExtratorSoAceitaOsSitesDeSuaPlataforma() {
    assertThat(olx.suporta(URI.create("https://sp.olx.com.br/a"))).isTrue();
    assertThat(olx.suporta(URI.create("https://www.webmotors.com.br/a"))).isFalse();
    assertThat(olx.suporta(URI.create("https://olx.com.br.golpe.com/a"))).isFalse();
    assertThat(webmotors.suporta(URI.create("https://www.webmotors.com.br/a"))).isTrue();
    assertThat(icarros.suporta(URI.create("https://www.icarros.com.br/a"))).isTrue();
    assertThat(icarros.suporta(URI.create("http://localhost:8080/a"))).isFalse();
  }

  @Test
  void convertePrecosEQuilometragemDeVariosFormatos() {
    assertThat(ExtratorBase.dinheiro("R$ 118.900")).isEqualByComparingTo("118900");
    assertThat(ExtratorBase.dinheiro("118900.00")).isEqualByComparingTo("118900");
    assertThat(ExtratorBase.dinheiro("118.900,50")).isEqualByComparingTo("118900.50");
    assertThat(ExtratorBase.dinheiro("Sob consulta")).isNull();
    assertThat(ExtratorBase.inteiro("78.500 km")).isEqualTo(78500);
    assertThat(ExtratorBase.inteiro("zero km")).isNull();
  }
}
