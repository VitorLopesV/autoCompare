package br.com.autocompare.comum;

/**
 * Pedido entendido, mas que não pode ser atendido (HTTP 422), por exemplo uma extração que falhou.
 */
public class NaoProcessavelException extends RuntimeException {
  public NaoProcessavelException(String mensagem) {
    super(mensagem);
  }
}
