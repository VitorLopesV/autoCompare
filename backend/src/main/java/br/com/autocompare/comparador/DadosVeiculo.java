package br.com.autocompare.comparador;

import br.com.autocompare.veiculo.Cambio;
import br.com.autocompare.veiculo.Combustivel;
import br.com.autocompare.veiculo.Documentacao;
import br.com.autocompare.veiculo.EstadoConservacao;
import br.com.autocompare.veiculo.EstadoVeiculo;
import br.com.autocompare.veiculo.HistoricoAcidentes;
import br.com.autocompare.veiculo.HistoricoManutencao;
import br.com.autocompare.veiculo.VeiculoResposta;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Dados do veículo que o Comparador enxerga: só o cadastro do veículo (nunca dados do Financeiro).
 * Campo {@code null} = "Não informado".
 */
public record DadosVeiculo(
    UUID id,
    String descricao,
    EstadoVeiculo estado,
    String marca,
    String modelo,
    Integer ano,
    String cor,
    Cambio cambio,
    Combustivel combustivel,
    Integer quilometragem,
    BigDecimal valorAnunciado,
    BigDecimal valorDesejado,
    BigDecimal fipeValor,
    BigDecimal fipeDiferencaPercentual,
    EstadoConservacao estadoConservacao,
    HistoricoManutencao historicoManutencao,
    HistoricoAcidentes historicoAcidentes,
    Integer quantidadeProprietarios,
    Documentacao documentacao,
    String observacoes) {

  public static DadosVeiculo de(VeiculoResposta v) {
    String descricao = v.marca() + " " + v.modelo() + (v.ano() == null ? "" : " " + v.ano());
    return new DadosVeiculo(
        v.id(),
        descricao,
        v.estado(),
        v.marca(),
        v.modelo(),
        v.ano(),
        v.cor(),
        v.cambio(),
        v.combustivel(),
        v.quilometragem(),
        v.valorAnunciado(),
        v.valorDesejado(),
        v.fipe() == null ? null : v.fipe().valor(),
        v.fipe() == null ? null : v.fipe().diferencaPercentual(),
        v.estadoConservacao(),
        v.historicoManutencao(),
        v.historicoAcidentes(),
        v.quantidadeProprietarios(),
        v.documentacao(),
        v.observacoes());
  }
}
