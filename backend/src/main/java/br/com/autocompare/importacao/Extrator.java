package br.com.autocompare.importacao;

import java.net.URI;
import java.util.List;
import org.jsoup.nodes.Document;

/** Lê os dados de um anúncio de uma plataforma específica. */
public interface Extrator {

  String plataforma();

  boolean suporta(URI url);

  /** Devolve o que a página informa; o que não achar fica nulo. */
  Rascunho extrair(Document pagina, String url);

  /** A página diz que o anúncio foi removido, expirou ou ficou indisponível? */
  boolean anuncioRemovido(Document pagina);

  /** Endereços das fotos do anúncio (absolutos, sem repetição). */
  List<String> fotos(Document pagina);
}
