package br.com.autocompare.importacao;

import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.springframework.stereotype.Component;

/** Baixa fotos de anúncios (até 10 MB), recusando endereços da rede local. */
@Component
public class HttpBaixadorDeImagens implements BaixadorDeImagens {

  private static final long MAXIMO = 10L * 1024 * 1024;

  private final HttpClient http =
      HttpClient.newBuilder()
          .connectTimeout(Duration.ofSeconds(8))
          .followRedirects(HttpClient.Redirect.NORMAL)
          .build();
  private final LimitadorDeRequisicoes limitador =
      new LimitadorDeRequisicoes(Duration.ofMillis(300));

  @Override
  public byte[] baixar(String url) {
    try {
      URI uri = URI.create(url);
      if (!publico(uri)) {
        return null;
      }
      limitador.aguardar(uri.getHost());
      HttpResponse<byte[]> r =
          http.send(
              HttpRequest.newBuilder(uri)
                  .timeout(Duration.ofSeconds(15))
                  .header("User-Agent", JsoupBaixador.AGENTE)
                  .build(),
              HttpResponse.BodyHandlers.ofByteArray());
      if (r.statusCode() != 200 || r.body().length == 0 || r.body().length > MAXIMO) {
        return null;
      }
      return r.body();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return null;
    } catch (Exception e) {
      return null;
    }
  }

  /**
   * http(s) e fora da rede local (evita usar o AutoCompare para alcançar o computador do usuário).
   */
  static boolean publico(URI uri) {
    try {
      String esquema = uri.getScheme();
      if (uri.getHost() == null || !("https".equals(esquema) || "http".equals(esquema))) {
        return false;
      }
      InetAddress a = InetAddress.getByName(uri.getHost());
      return !(a.isLoopbackAddress()
          || a.isSiteLocalAddress()
          || a.isLinkLocalAddress()
          || a.isAnyLocalAddress());
    } catch (Exception e) {
      return false;
    }
  }
}
