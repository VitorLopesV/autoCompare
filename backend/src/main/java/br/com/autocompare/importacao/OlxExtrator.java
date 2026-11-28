package br.com.autocompare.importacao;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * OLX: lê os dados do anúncio embutidos na página ({@code __NEXT_DATA__}) e os dados estruturados.
 */
@Component
public class OlxExtrator extends ExtratorBase {

  public OlxExtrator(ObjectMapper json) {
    super(json);
  }

  @Override
  public String plataforma() {
    return "OLX";
  }

  @Override
  protected Set<String> dominios() {
    return Set.of("olx.com.br");
  }

  @Override
  protected void lerEspecifico(Document pagina, Map<String, Object> campos) {
    JsonNode anuncio = anuncio(pagina);
    if (anuncio.isMissingNode()) {
      return;
    }
    Map<String, String> propriedades = new LinkedHashMap<>();
    for (JsonNode p : anuncio.path("properties")) {
      String valor = texto(p.path("value"));
      if (valor != null) {
        propriedades.putIfAbsent(normalizar(p.path("name").asString("")), valor);
        propriedades.putIfAbsent(normalizar(p.path("label").asString("")), valor);
      }
    }
    colocar(campos, "marca", propriedades.getOrDefault("vehicle brand", propriedades.get("marca")));
    colocar(
        campos, "modelo", propriedades.getOrDefault("vehicle model", propriedades.get("modelo")));
    colocar(
        campos, "versao", propriedades.getOrDefault("vehicle version", propriedades.get("versao")));
    colocar(campos, "ano", ano(propriedades.getOrDefault("regdate", propriedades.get("ano"))));
    colocar(
        campos,
        "quilometragem",
        inteiro(propriedades.getOrDefault("mileage", propriedades.get("quilometragem"))));
    colocar(
        campos, "cambio", cambio(propriedades.getOrDefault("gearbox", propriedades.get("cambio"))));
    colocar(
        campos,
        "combustivel",
        combustivel(
            propriedades.get("combustivel") != null
                ? propriedades.get("combustivel")
                : propriedades.get("fuel")));
    colocar(campos, "cor", propriedades.getOrDefault("carcolor", propriedades.get("cor")));
    colocar(campos, "valorAnunciado", dinheiro(texto(anuncio.path("price"))));
    colocar(campos, "vendedor", texto(anuncio.path("user").path("name")));
    JsonNode local = anuncio.path("location");
    String municipio = texto(local.path("municipality"));
    String uf = texto(local.path("uf"));
    if (municipio != null) {
      colocar(campos, "localizacao", uf == null ? municipio : municipio + " - " + uf);
    }
  }

  @Override
  protected void fotosEspecificas(Document pagina, Set<String> urls) {
    for (JsonNode imagem : anuncio(pagina).path("images")) {
      String u = imagem.path("original").asString("");
      if (u.startsWith("http")) {
        urls.add(u);
      }
    }
  }

  /**
   * O anúncio vem em {@code <script id="initial-data" data-json="...">} (formato atual da OLX, com
   * {@code ad} na raiz) ou, em páginas antigas, em {@code __NEXT_DATA__}.
   */
  private JsonNode anuncio(Document pagina) {
    try {
      Element dados = pagina.selectFirst("script#initial-data[data-json]");
      if (dados != null) {
        JsonNode ad = json.readTree(dados.attr("data-json")).path("ad");
        if (!ad.isMissingNode()) {
          return ad;
        }
      }
      Element script = pagina.selectFirst("script#__NEXT_DATA__");
      if (script != null) {
        return json.readTree(script.data()).path("props").path("pageProps").path("ad");
      }
    } catch (RuntimeException e) {
      // dados malformados: segue sem eles
    }
    return tools.jackson.databind.node.MissingNode.getInstance();
  }
}
