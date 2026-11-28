package br.com.autocompare.importacao;

import java.util.List;

/**
 * Resultado da importação: o rascunho (nada foi salvo), os campos obtidos automaticamente, as fotos
 * do anúncio (guardadas numa pasta temporária até concluir o cadastro) e avisos para o usuário.
 */
public record ImportacaoResposta(
    Rascunho rascunho,
    List<String> camposAutomaticos,
    List<FotoRascunho> fotos,
    List<String> avisos) {

  /** {@code token} é enviado em {@code fotosImportadas} ao concluir o cadastro. */
  public record FotoRascunho(String token, String nomeOriginal) {}
}
