package br.com.autocompare.importacao;

import java.util.Set;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/** iCarros: lê os dados estruturados da página (JSON-LD) e as fichas "rótulo: valor". */
@Component
public class IcarrosExtrator extends ExtratorBase {

  public IcarrosExtrator(ObjectMapper json) {
    super(json);
  }

  @Override
  public String plataforma() {
    return "iCarros";
  }

  @Override
  protected Set<String> dominios() {
    return Set.of("icarros.com.br", "icarros.com");
  }
}
