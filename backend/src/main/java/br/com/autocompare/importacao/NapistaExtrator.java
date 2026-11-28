package br.com.autocompare.importacao;

import java.util.Map;
import java.util.Set;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.MissingNode;

/** Napista: lê a oferta embutida na página ({@code __NEXT_DATA__} → {@code pageProps.offer}). */
@Component
public class NapistaExtrator extends ExtratorBase {

  public NapistaExtrator(ObjectMapper json) {
    super(json);
  }

  @Override
  public String plataforma() {
    return "Napista";
  }

  @Override
  protected Set<String> dominios() {
    return Set.of("napista.com.br");
  }

  @Override
  protected void lerEspecifico(Document pagina, Map<String, Object> campos) {
    JsonNode oferta = oferta(pagina);
    if (oferta.isMissingNode()) {
      return;
    }
    JsonNode anuncio = oferta.path("offer");
    JsonNode modelo = oferta.path("modelDetails");
    colocar(campos, "marca", texto(modelo.path("make")));
    colocar(campos, "modelo", texto(modelo.path("model")));
    colocar(campos, "versao", texto(modelo.path("version")));
    colocar(campos, "ano", anoDoAnuncio(anuncio));
    colocar(campos, "quilometragem", inteiro(texto(anuncio.path("mileage"))));
    colocar(campos, "cambio", cambio(texto(anuncio.path("transmissionType"))));
    colocar(campos, "combustivel", combustivel(texto(anuncio.path("fuelType"))));
    colocar(campos, "cor", texto(anuncio.path("color")));
    colocar(campos, "valorAnunciado", dinheiro(texto(anuncio.path("price"))));
    colocar(campos, "vendedor", texto(anuncio.path("seller")));
    JsonNode local = anuncio.path("location");
    String cidade = texto(local.path("city"));
    String uf = texto(local.path("uf"));
    if (cidade != null) {
      colocar(campos, "localizacao", uf == null ? cidade : cidade + " - " + uf);
    }
    colocar(campos, "observacoes", texto(anuncio.path("description")));
  }

  private static Integer anoDoAnuncio(JsonNode anuncio) {
    String modelYear = texto(anuncio.path("modelYear"));
    return ano(modelYear != null ? modelYear : texto(anuncio.path("manufacturedYear")));
  }

  @Override
  protected void fotosEspecificas(Document pagina, Set<String> urls) {
    for (JsonNode foto : oferta(pagina).path("offer").path("photos")) {
      String u = foto.path("url").asString("");
      if (u.startsWith("http")) {
        urls.add(u);
      }
    }
  }

  @Override
  public boolean anuncioRemovido(Document pagina) {
    String status = texto(oferta(pagina).path("offer").path("status"));
    return (status != null && !status.equals("PUBLISHED")) || super.anuncioRemovido(pagina);
  }

  private JsonNode oferta(Document pagina) {
    Element script = pagina.selectFirst("script#__NEXT_DATA__");
    if (script == null) {
      return MissingNode.getInstance();
    }
    try {
      return json.readTree(script.data()).path("props").path("pageProps").path("offer");
    } catch (RuntimeException e) {
      return MissingNode.getInstance();
    }
  }
}
