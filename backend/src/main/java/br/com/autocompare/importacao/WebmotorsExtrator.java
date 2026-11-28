package br.com.autocompare.importacao;

import java.util.Set;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/** Webmotors: lê os dados estruturados da página (JSON-LD) e as fichas "rótulo: valor". */
@Component
public class WebmotorsExtrator extends ExtratorBase {

  public WebmotorsExtrator(ObjectMapper json) {
    super(json);
  }

  @Override
  public String plataforma() {
    return "Webmotors";
  }

  @Override
  protected Set<String> dominios() {
    return Set.of("webmotors.com.br");
  }
}
