package br.com.autocompare.historico;

import java.time.OffsetDateTime;
import java.util.UUID;

public record EventoResposta(
    UUID id,
    UUID veiculoId,
    String veiculo,
    String campo,
    String valorAnterior,
    String novoValor,
    OrigemAlteracao origem,
    OffsetDateTime ocorridoEm) {

  public static EventoResposta de(EventoHistorico e) {
    return new EventoResposta(
        e.getId(),
        e.getVeiculoId(),
        e.getVeiculoDescricao(),
        e.getCampo(),
        e.getValorAnterior(),
        e.getNovoValor(),
        e.getOrigem(),
        e.getOcorridoEm());
  }
}
