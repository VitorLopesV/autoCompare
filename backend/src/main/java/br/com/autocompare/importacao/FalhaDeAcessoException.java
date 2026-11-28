package br.com.autocompare.importacao;

/** Não foi possível acessar a página (rede, tempo esgotado, bloqueio). */
public class FalhaDeAcessoException extends RuntimeException {
  public FalhaDeAcessoException(String mensagem, Throwable causa) {
    super(mensagem, causa);
  }
}
