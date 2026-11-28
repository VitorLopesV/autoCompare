package br.com.autocompare.comum;

import java.util.Map;

/** Dados inválidos (HTTP 400), opcionalmente com a mensagem de cada campo. */
public class RequisicaoInvalidaException extends RuntimeException {

  private final transient Map<String, String> campos;

  public RequisicaoInvalidaException(String mensagem) {
    this(mensagem, null);
  }

  public RequisicaoInvalidaException(String mensagem, Map<String, String> campos) {
    super(mensagem);
    this.campos = campos;
  }

  public Map<String, String> getCampos() {
    return campos;
  }
}
