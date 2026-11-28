package br.com.autocompare.importacao;

/** Baixa a foto de um anúncio. Devolve {@code null} se não for possível ou permitido. */
public interface BaixadorDeImagens {
  byte[] baixar(String url);
}
