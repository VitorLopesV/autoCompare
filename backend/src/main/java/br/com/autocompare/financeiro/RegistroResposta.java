package br.com.autocompare.financeiro;

import br.com.autocompare.financeiro.CalculadoraFinanciamento.Calculado;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Registro financeiro como a API devolve. Os campos do topo são os valores <b>informados</b> pelo
 * usuário (nulos quando não informados); {@code calculado} traz o que o sistema calculou.
 */
public record RegistroResposta(
    UUID id,
    TipoRegistro tipo,
    Resumo instituicao,
    Resumo veiculo,
    BigDecimal valorVeiculo,
    BigDecimal valorEntrada,
    BigDecimal valorFinanciado,
    BigDecimal taxaJurosMensal,
    Integer quantidadeParcelas,
    BigDecimal valorParcela,
    StatusProposta status,
    String observacoes,
    Calculado calculado,
    OffsetDateTime criadoEm,
    OffsetDateTime atualizadoEm) {

  /** Identificação curta de instituição ou veículo. */
  public record Resumo(UUID id, String nome) {}

  public static RegistroResposta de(RegistroFinanceiro r, Resumo instituicao, Resumo veiculo) {
    return new RegistroResposta(
        r.getId(),
        r.getTipo(),
        instituicao,
        veiculo,
        r.getValorVeiculo(),
        r.getValorEntrada(),
        r.getValorFinanciado(),
        r.getTaxaJurosMensal(),
        r.getQuantidadeParcelas(),
        r.getValorParcela(),
        r.getStatus(),
        r.getObservacoes(),
        calcular(r),
        r.getCriadoEm(),
        r.getAtualizadoEm());
  }

  public static Calculado calcular(RegistroFinanceiro r) {
    if (r.getTipo() == TipoRegistro.SIMULACAO) {
      return CalculadoraFinanciamento.simular(
          r.getValorVeiculo(),
          r.getValorEntrada(),
          r.getTaxaJurosMensal(),
          r.getQuantidadeParcelas());
    }
    return CalculadoraFinanciamento.derivar(
        r.getValorEntrada(),
        r.getValorFinanciado(),
        r.getValorParcela(),
        r.getQuantidadeParcelas());
  }
}
