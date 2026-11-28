package br.com.autocompare.importacao;

import br.com.autocompare.veiculo.Cambio;
import br.com.autocompare.veiculo.Combustivel;
import java.math.BigDecimal;
import java.net.URI;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Leitura comum das páginas de anúncio: dados estruturados (JSON-LD), pares "rótulo: valor" e
 * metadados. Cada plataforma acrescenta o que é só dela.
 */
abstract class ExtratorBase implements Extrator {

  private static final Pattern ANO_DUPLO =
      Pattern.compile("\\b((?:19|20)\\d{2})\\s*/\\s*((?:19|20)\\d{2})\\b");
  private static final Pattern ANO = Pattern.compile("\\b(19[5-9]\\d|20[0-4]\\d)\\b");
  private static final List<String> MARCAS_DE_REMOVIDO =
      List.of(
          "anuncio nao esta mais disponivel",
          "anuncio removido",
          "anuncio foi removido",
          "anuncio expirado",
          "anuncio encerrado",
          "anuncio indisponivel",
          "este anuncio nao existe mais",
          "veiculo nao esta mais disponivel",
          "veiculo indisponivel",
          "oferta nao esta mais disponivel");

  protected final ObjectMapper json;

  protected ExtratorBase(ObjectMapper json) {
    this.json = json;
  }

  protected abstract Set<String> dominios();

  /** Dados que só esta plataforma sabe ler (têm prioridade sobre os genéricos). */
  protected void lerEspecifico(Document pagina, Map<String, Object> campos) {}

  @Override
  public boolean suporta(URI url) {
    String host = url.getHost();
    if (host == null) {
      return false;
    }
    String h = host.toLowerCase(Locale.ROOT);
    return dominios().stream().anyMatch(d -> h.equals(d) || h.endsWith("." + d));
  }

  @Override
  public Rascunho extrair(Document pagina, String url) {
    Map<String, Object> campos = new LinkedHashMap<>();
    lerEspecifico(pagina, campos);
    lerJsonLd(pagina, campos);
    lerRotulos(pagina, campos);
    return Rascunho.de(campos, url);
  }

  @Override
  public boolean anuncioRemovido(Document pagina) {
    String texto = normalizar(pagina.text());
    return MARCAS_DE_REMOVIDO.stream().anyMatch(texto::contains);
  }

  @Override
  public List<String> fotos(Document pagina) {
    Set<String> urls = new LinkedHashSet<>();
    for (JsonNode no : blocosJsonLd(pagina)) {
      JsonNode imagem = no.path("image");
      if (imagem.isArray()) {
        imagem.forEach(i -> adicionarImagem(urls, i));
      } else {
        adicionarImagem(urls, imagem);
      }
    }
    for (Element meta : pagina.select("meta[property=og:image]")) {
      String u = meta.absUrl("content");
      if (u.isEmpty()) {
        u = meta.attr("content");
      }
      if (u.startsWith("http")) {
        urls.add(u);
      }
    }
    fotosEspecificas(pagina, urls);
    return urls.stream().limit(10).toList();
  }

  protected void fotosEspecificas(Document pagina, Set<String> urls) {}

  private static void adicionarImagem(Set<String> urls, JsonNode imagem) {
    String u = imagem.isObject() ? imagem.path("url").asString("") : imagem.asString("");
    if (u.startsWith("http")) {
      urls.add(u);
    }
  }

  // ---------- JSON-LD ----------

  protected List<JsonNode> blocosJsonLd(Document pagina) {
    List<JsonNode> nos = new ArrayList<>();
    for (Element script : pagina.select("script[type=application/ld+json]")) {
      try {
        JsonNode raiz = json.readTree(script.data());
        if (raiz.isArray()) {
          raiz.forEach(nos::add);
        } else if (raiz.has("@graph")) {
          raiz.get("@graph").forEach(nos::add);
        } else {
          nos.add(raiz);
        }
      } catch (RuntimeException e) {
        // bloco malformado: ignora
      }
    }
    return nos;
  }

  private void lerJsonLd(Document pagina, Map<String, Object> campos) {
    for (JsonNode no : blocosJsonLd(pagina)) {
      String tipo = no.path("@type").asString("");
      if (!List.of("Car", "Vehicle", "Product", "Motorcycle", "Offer").contains(tipo)) {
        continue;
      }
      colocar(campos, "marca", texto(no.path("brand")));
      colocar(campos, "modelo", texto(no.path("model")));
      colocar(campos, "versao", texto(no.path("vehicleConfiguration")));
      for (String chave : List.of("vehicleModelDate", "modelDate", "productionDate")) {
        colocar(campos, "ano", ano(texto(no.path(chave))));
      }
      JsonNode km = no.path("mileageFromOdometer");
      colocar(
          campos, "quilometragem", inteiro(km.isObject() ? texto(km.path("value")) : texto(km)));
      colocar(campos, "cambio", cambio(texto(no.path("vehicleTransmission"))));
      colocar(campos, "combustivel", combustivel(texto(no.path("fuelType"))));
      colocar(campos, "cor", texto(no.path("color")));
      JsonNode oferta = no.path("offers");
      if (oferta.isArray() && !oferta.isEmpty()) {
        oferta = oferta.get(0);
      }
      if (!oferta.isMissingNode()) {
        colocar(campos, "valorAnunciado", dinheiro(texto(oferta.path("price"))));
        colocar(campos, "vendedor", texto(oferta.path("seller")));
        JsonNode endereco = oferta.path("availableAtOrFrom").path("address");
        colocar(campos, "localizacao", texto(endereco.path("addressLocality")));
      }
    }
  }

  // ---------- pares "Rótulo: valor" (dt/dd, linhas de lista) ----------

  private void lerRotulos(Document pagina, Map<String, Object> campos) {
    Map<String, String> pares = new LinkedHashMap<>();
    for (Element dt : pagina.select("dt")) {
      Element dd = dt.nextElementSibling();
      if (dd != null && dd.tagName().equals("dd")) {
        pares.putIfAbsent(normalizar(dt.text()), dd.text().trim());
      }
    }
    for (Element li : pagina.select("li, p")) {
      String t = li.text();
      int i = t.indexOf(':');
      if (i > 0 && i < 30 && t.length() > i + 1) {
        pares.putIfAbsent(normalizar(t.substring(0, i)), t.substring(i + 1).trim());
      }
    }
    aplicarRotulos(pares, campos);
  }

  protected void aplicarRotulos(Map<String, String> pares, Map<String, Object> campos) {
    colocar(campos, "marca", pares.get("marca"));
    colocar(campos, "modelo", pares.get("modelo"));
    colocar(campos, "versao", pares.get("versao"));
    colocar(campos, "ano", ano(pares.getOrDefault("ano", pares.get("ano modelo"))));
    colocar(campos, "cambio", cambio(pares.getOrDefault("cambio", pares.get("transmissao"))));
    colocar(campos, "combustivel", combustivel(pares.get("combustivel")));
    colocar(
        campos,
        "quilometragem",
        inteiro(
            pares.getOrDefault(
                "quilometragem", pares.getOrDefault("km", pares.get("kilometragem")))));
    colocar(campos, "cor", pares.get("cor"));
    colocar(campos, "valorAnunciado", dinheiro(pares.getOrDefault("preco", pares.get("valor"))));
    colocar(campos, "vendedor", pares.getOrDefault("vendedor", pares.get("anunciante")));
    colocar(campos, "localizacao", pares.getOrDefault("localizacao", pares.get("cidade")));
  }

  // ---------- conversões ----------

  protected static void colocar(Map<String, Object> campos, String chave, Object valor) {
    if (valor != null && !(valor instanceof String s && s.isBlank())) {
      campos.putIfAbsent(chave, valor instanceof String s ? s.trim() : valor);
    }
  }

  /** Texto de um nó que pode ser valor simples ou objeto com {@code name}. */
  protected static String texto(JsonNode no) {
    if (no == null || no.isMissingNode() || no.isNull()) {
      return null;
    }
    if (no.isObject()) {
      return texto(no.path("name"));
    }
    String t = no.asString("");
    return t.isBlank() ? null : t;
  }

  protected static String normalizar(String t) {
    if (t == null) {
      return "";
    }
    return Normalizer.normalize(t, Normalizer.Form.NFD)
        .replaceAll("\\p{M}+", "")
        .toLowerCase(Locale.ROOT)
        .replaceAll("[^a-z0-9]+", " ")
        .trim();
  }

  protected static Integer ano(String t) {
    if (t == null) {
      return null;
    }
    // "2015/2016" é ano de fabricação/ano-modelo: vale o ano-modelo (o segundo).
    Matcher duplo = ANO_DUPLO.matcher(t);
    if (duplo.find()) {
      return Integer.valueOf(duplo.group(2));
    }
    Matcher m = ANO.matcher(t);
    return m.find() ? Integer.valueOf(m.group(1)) : null;
  }

  protected static Integer inteiro(String t) {
    if (t == null) {
      return null;
    }
    String digitos = t.replaceAll("[^0-9]", "");
    if (digitos.isEmpty() || digitos.length() > 9) {
      return null;
    }
    return Integer.valueOf(digitos);
  }

  /** "R$ 118.900", "118900.00", "118.900,50" → BigDecimal; texto sem número → null. */
  protected static BigDecimal dinheiro(String t) {
    if (t == null) {
      return null;
    }
    String s = t.replace("R$", "").replaceAll("\\s", "");
    if (!s.matches("[0-9.,]+")) {
      return null;
    }
    if (s.contains(",")) {
      s = s.replace(".", "").replace(",", ".");
    } else if (s.matches("\\d{1,3}(\\.\\d{3})+")) {
      s = s.replace(".", "");
    }
    try {
      BigDecimal valor = new BigDecimal(s);
      return valor.signum() > 0 ? valor.setScale(2, java.math.RoundingMode.HALF_UP) : null;
    } catch (NumberFormatException e) {
      return null;
    }
  }

  protected static Cambio cambio(String t) {
    String n = normalizar(t);
    if (n.isEmpty()) {
      return null;
    }
    if (n.contains("automatizad")) return Cambio.AUTOMATIZADO;
    if (n.contains("cvt")) return Cambio.CVT;
    if (n.contains("automatic")) return Cambio.AUTOMATICO;
    if (n.contains("manual")) return Cambio.MANUAL;
    return null;
  }

  protected static Combustivel combustivel(String t) {
    String n = normalizar(t);
    if (n.isEmpty()) {
      return null;
    }
    if (n.contains("flex") || (n.contains("gasolina") && n.contains("alcool")))
      return Combustivel.FLEX;
    if (n.contains("hibrid")) return Combustivel.HIBRIDO;
    if (n.contains("eletric")) return Combustivel.ELETRICO;
    if (n.contains("diesel")) return Combustivel.DIESEL;
    if (n.contains("gnv") || n.contains("gas natural")) return Combustivel.GNV;
    if (n.contains("alcool") || n.contains("etanol")) return Combustivel.ETANOL;
    if (n.contains("gasolina")) return Combustivel.GASOLINA;
    return null;
  }
}
