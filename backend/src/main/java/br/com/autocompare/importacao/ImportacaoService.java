package br.com.autocompare.importacao;

import br.com.autocompare.comum.NaoProcessavelException;
import br.com.autocompare.comum.RequisicaoInvalidaException;
import br.com.autocompare.veiculo.FotoArmazenamento;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ImportacaoService {

  private static final String PLATAFORMAS = "OLX, Webmotors, iCarros e Napista";

  private final List<Extrator> extratores;
  private final BaixadorDePagina baixador;
  private final BaixadorDeImagens imagens;
  private final FotoArmazenamento armazenamento;

  /** Lê o anúncio e devolve um rascunho. Não salva nada. */
  public ImportacaoResposta importar(String url) {
    URI uri = analisar(url);
    Extrator extrator =
        extratores.stream()
            .filter(e -> e.suporta(uri))
            .findFirst()
            .orElseThrow(
                () ->
                    new NaoProcessavelException(
                        "Este site ainda não é suportado. Importamos anúncios de "
                            + PLATAFORMAS
                            + ". Você pode cadastrar o veículo manualmente."));

    RespostaPagina resposta;
    try {
      resposta = baixador.baixar(url);
    } catch (FalhaDeAcessoException e) {
      throw new NaoProcessavelException(
          "Não foi possível acessar o anúncio agora. Confira o link ou cadastre o veículo manualmente.");
    }
    if (resposta.status() == 404 || resposta.status() == 410) {
      throw new NaoProcessavelException(
          "O anúncio não foi encontrado: o link pode estar errado ou o anúncio foi removido.");
    }
    if (resposta.status() >= 400) {
      throw new NaoProcessavelException(
          "A plataforma recusou o acesso ao anúncio (código "
              + resposta.status()
              + "). Cadastre o veículo manualmente.");
    }

    Document pagina = Jsoup.parse(resposta.html(), url);
    Rascunho rascunho = extrator.extrair(pagina, url);
    if (rascunho.camposEncontrados().isEmpty()) {
      throw new NaoProcessavelException(
          "Não conseguimos ler os dados deste anúncio. Cadastre o veículo manualmente.");
    }

    List<String> avisos = new ArrayList<>();
    List<String> ausentes = rascunho.obrigatoriosAusentes();
    if (!ausentes.isEmpty()) {
      avisos.add(
          "Não encontramos no anúncio: " + String.join(", ", ausentes) + ". Preencha manualmente.");
    }

    List<ImportacaoResposta.FotoRascunho> fotos = new ArrayList<>();
    int falhas = 0;
    int numero = 1;
    for (String endereco : extrator.fotos(pagina)) {
      byte[] bytes = imagens.baixar(endereco);
      String tipo =
          bytes == null ? null : br.com.autocompare.veiculo.FotoService.detectarTipo(bytes);
      if (tipo == null) {
        falhas++;
        continue;
      }
      String token = armazenamento.gravarTemporaria(bytes, extensao(tipo));
      fotos.add(
          new ImportacaoResposta.FotoRascunho(token, "anuncio-" + numero++ + "." + extensao(tipo)));
    }
    if (falhas > 0 && fotos.isEmpty()) {
      avisos.add("Não foi possível importar as fotos do anúncio. Você pode adicioná-las depois.");
    }
    armazenamento.limparTemporarias(java.time.Duration.ofHours(24));

    return new ImportacaoResposta(rascunho, rascunho.camposEncontrados(), fotos, avisos);
  }

  /** O link precisa ser http(s) válido. */
  static URI analisar(String url) {
    try {
      URI uri = URI.create(url.trim());
      String esquema = uri.getScheme();
      if (uri.getHost() == null
          || !("http".equalsIgnoreCase(esquema) || "https".equalsIgnoreCase(esquema))) {
        throw new IllegalArgumentException();
      }
      return uri;
    } catch (IllegalArgumentException e) {
      throw new RequisicaoInvalidaException(
          "O link não é válido.",
          java.util.Map.of(
              "url", "Informe o endereço completo do anúncio, começando com https://"));
    }
  }

  private static String extensao(String tipo) {
    return switch (tipo) {
      case "image/jpeg" -> "jpg";
      case "image/png" -> "png";
      default -> "webp";
    };
  }
}
