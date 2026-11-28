package br.com.autocompare.financeiro;

import java.time.OffsetDateTime;
import java.util.UUID;

public record InstituicaoResposta(
    UUID id,
    String nome,
    String tipo,
    String observacoes,
    OffsetDateTime criadoEm,
    OffsetDateTime atualizadoEm) {

  static InstituicaoResposta de(InstituicaoFinanceira i) {
    return new InstituicaoResposta(
        i.getId(),
        i.getNome(),
        i.getTipo(),
        i.getObservacoes(),
        i.getCriadoEm(),
        i.getAtualizadoEm());
  }
}
