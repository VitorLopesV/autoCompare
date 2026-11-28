package br.com.autocompare.importacao;

/** Baixa a página de um anúncio. Atrás de interface para os testes não usarem a internet. */
public interface BaixadorDePagina {

  /**
   * @throws FalhaDeAcessoException quando a página não pôde ser acessada
   */
  RespostaPagina baixar(String url);
}
