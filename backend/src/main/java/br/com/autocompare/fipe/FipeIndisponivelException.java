package br.com.autocompare.fipe;

/** A fonte FIPE não respondeu (rede, limite de uso, erro do servidor). Não impede o cadastro. */
public class FipeIndisponivelException extends RuntimeException {
  public FipeIndisponivelException(String mensagem, Throwable causa) {
    super(mensagem, causa);
  }
}
