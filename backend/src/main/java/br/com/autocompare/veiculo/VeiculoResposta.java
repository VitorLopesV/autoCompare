package br.com.autocompare.veiculo;

import br.com.autocompare.comum.OrigemDado;
import br.com.autocompare.fipe.FipeResposta;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Veículo como a API devolve. Informação ausente vem como {@code null}, nunca preenchida. {@code
 * origens} diz, campo a campo, se o dado foi cadastrado pelo usuário ou obtido automaticamente.
 */
public record VeiculoResposta(
    UUID id,
    String marca,
    String modelo,
    String versao,
    Integer ano,
    Cambio cambio,
    Combustivel combustivel,
    Integer quilometragem,
    String cor,
    BigDecimal valorAnunciado,
    String vendedor,
    EstadoVeiculo estado,
    String linkAnuncio,
    BigDecimal valorDesejado,
    String localizacao,
    EstadoConservacao estadoConservacao,
    HistoricoManutencao historicoManutencao,
    HistoricoAcidentes historicoAcidentes,
    Integer quantidadeProprietarios,
    Documentacao documentacao,
    String observacoes,
    List<String> camposAutomaticos,
    Map<String, OrigemDado> origens,
    AnuncioStatus anuncioStatus,
    FipeResposta fipe,
    List<FotoResposta> fotos,
    OffsetDateTime criadoEm,
    OffsetDateTime atualizadoEm) {

  public static VeiculoResposta de(Veiculo v, List<Foto> fotos) {
    List<String> automaticos =
        v.getCamposAutomaticos() == null ? List.of() : v.getCamposAutomaticos();
    Map<String, OrigemDado> origens = new java.util.LinkedHashMap<>();
    for (String campo : VeiculoCampos.ROTULOS.keySet()) {
      origens.put(campo, automaticos.contains(campo) ? OrigemDado.AUTOMATICO : OrigemDado.USUARIO);
    }
    return new VeiculoResposta(
        v.getId(),
        v.getMarca(),
        v.getModelo(),
        v.getVersao(),
        v.getAno(),
        v.getCambio(),
        v.getCombustivel(),
        v.getQuilometragem(),
        v.getCor(),
        v.getValorAnunciado(),
        v.getVendedor(),
        v.getEstado(),
        v.getLinkAnuncio(),
        v.getValorDesejado(),
        v.getLocalizacao(),
        v.getEstadoConservacao(),
        v.getHistoricoManutencao(),
        v.getHistoricoAcidentes(),
        v.getQuantidadeProprietarios(),
        v.getDocumentacao(),
        v.getObservacoes(),
        automaticos,
        origens,
        v.getAnuncioStatus(),
        FipeResposta.de(v),
        fotos.stream().map(FotoResposta::de).toList(),
        v.getCriadoEm(),
        v.getAtualizadoEm());
  }
}
