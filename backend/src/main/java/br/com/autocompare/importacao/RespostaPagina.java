package br.com.autocompare.importacao;

/** Página baixada: código HTTP e o HTML. */
public record RespostaPagina(int status, String html) {}
