package br.com.autocompare.fipe;

import br.com.autocompare.veiculo.Combustivel;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Consulta a API pública da FIPE (Parallelum, sem chave). As listas de marcas e modelos são
 * guardadas na memória para não estourar o limite de uso da API.
 */
@Component
@Slf4j
public class ParallelumFipeClient implements FipeClient {

  private static final Duration VALIDADE_LISTAS = Duration.ofHours(24);
  private static final Duration VALIDADE_PRECOS = Duration.ofHours(6);

  private record Guardado(Object valor, long expiraEm) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  record Preco(String price, String referenceMonth) {}

  private final RestClient http;
  private final ConcurrentHashMap<String, Guardado> cache = new ConcurrentHashMap<>();

  public ParallelumFipeClient(
      @Value("${autocompare.fipe.url:https://fipe.parallelum.com.br/api/v2}") String url) {
    JdkClientHttpRequestFactory fabrica =
        new JdkClientHttpRequestFactory(
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build());
    fabrica.setReadTimeout(Duration.ofSeconds(6));
    this.http = RestClient.builder().baseUrl(url).requestFactory(fabrica).build();
  }

  @Override
  public Optional<FipeConsulta> consultar(
      String marca, String modelo, String versao, int ano, Combustivel combustivel) {
    try {
      Optional<FipeItem> m = FipeCorrespondencia.escolherMarca(marcas(), marca);
      if (m.isEmpty()) {
        return Optional.empty();
      }
      Optional<FipeItem> mo =
          FipeCorrespondencia.escolherModelo(modelos(m.get().code()), modelo, versao);
      if (mo.isEmpty()) {
        return Optional.empty();
      }
      Optional<FipeItem> a =
          FipeCorrespondencia.escolherAno(anos(m.get().code(), mo.get().code()), ano, combustivel);
      if (a.isEmpty()) {
        return Optional.empty();
      }
      Preco preco = preco(m.get().code(), mo.get().code(), a.get().code());
      if (preco == null || preco.price() == null) {
        return Optional.empty();
      }
      return Optional.of(
          new FipeConsulta(
              FipeCorrespondencia.valor(preco.price()),
              FipeCorrespondencia.mesReferencia(preco.referenceMonth())));
    } catch (HttpClientErrorException.NotFound e) {
      return Optional.empty();
    } catch (RestClientException | NumberFormatException e) {
      throw new FipeIndisponivelException("A consulta à Tabela FIPE falhou: " + e.getMessage(), e);
    }
  }

  private List<FipeItem> marcas() {
    return guardar("marcas", VALIDADE_LISTAS, () -> lista("/cars/brands"));
  }

  private List<FipeItem> modelos(String marca) {
    return guardar(
        "modelos/" + marca, VALIDADE_LISTAS, () -> lista("/cars/brands/" + marca + "/models"));
  }

  private List<FipeItem> anos(String marca, String modelo) {
    return guardar(
        "anos/" + marca + "/" + modelo,
        VALIDADE_PRECOS,
        () -> lista("/cars/brands/" + marca + "/models/" + modelo + "/years"));
  }

  private Preco preco(String marca, String modelo, String ano) {
    return guardar(
        "preco/" + marca + "/" + modelo + "/" + ano,
        VALIDADE_PRECOS,
        () ->
            http.get()
                .uri("/cars/brands/{m}/models/{mo}/years/{a}", marca, modelo, ano)
                .retrieve()
                .body(Preco.class));
  }

  private List<FipeItem> lista(String caminho) {
    List<FipeItem> itens =
        http.get().uri(caminho).retrieve().body(new ParameterizedTypeReference<>() {});
    return itens == null ? List.of() : itens;
  }

  @SuppressWarnings("unchecked")
  private <T> T guardar(String chave, Duration validade, Supplier<T> busca) {
    long agora = System.currentTimeMillis();
    Guardado existente = cache.get(chave);
    if (existente != null && existente.expiraEm() > agora) {
      return (T) existente.valor();
    }
    T valor = busca.get();
    if (valor != null) {
      cache.put(chave, new Guardado(valor, agora + validade.toMillis()));
    }
    return valor;
  }
}
