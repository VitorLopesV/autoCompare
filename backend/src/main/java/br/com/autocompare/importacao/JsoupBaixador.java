package br.com.autocompare.importacao;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Component;

/** Baixa páginas com o Jsoup, com timeout e intervalo entre requisições ao mesmo site. */
@Component
public class JsoupBaixador implements BaixadorDePagina {

  static final String AGENTE = "Mozilla/5.0 (compatible; AutoCompare/1.0; uso pessoal)";
  private static final int TIMEOUT_MS = 15_000;

  private final LimitadorDeRequisicoes limitador =
      new LimitadorDeRequisicoes(Duration.ofSeconds(2));

  @Override
  public RespostaPagina baixar(String url) {
    try {
      limitador.aguardar(URI.create(url).getHost());
      Connection.Response r =
          Jsoup.connect(url)
              .userAgent(AGENTE)
              .timeout(TIMEOUT_MS)
              .followRedirects(true)
              .ignoreHttpErrors(true)
              .maxBodySize(5 * 1024 * 1024)
              .execute();
      return new RespostaPagina(r.statusCode(), r.body());
    } catch (IOException | IllegalArgumentException e) {
      throw new FalhaDeAcessoException(e.getMessage(), e);
    }
  }
}
