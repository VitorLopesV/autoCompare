package br.com.autocompare.comum;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;

/** Formato único de erro: {@code {"message": "...", "fields": {"campo": "mensagem"}}}. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErroApi(String message, Map<String, String> fields) {

  public static ErroApi de(String mensagem) {
    return new ErroApi(mensagem, null);
  }
}
