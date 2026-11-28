package br.com.autocompare.veiculo;

import br.com.autocompare.comum.OrigemDado;
import java.util.UUID;

/** Dados de uma foto. O arquivo é baixado em {@code GET /api/fotos/{id}}. */
public record FotoResposta(
    UUID id,
    String nomeOriginal,
    String tipoConteudo,
    long tamanhoBytes,
    int ordem,
    OrigemDado origem) {

  public static FotoResposta de(Foto f) {
    return new FotoResposta(
        f.getId(),
        f.getNomeOriginal(),
        f.getTipoConteudo(),
        f.getTamanhoBytes(),
        f.getOrdem(),
        f.getOrigem());
  }
}
