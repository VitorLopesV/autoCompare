package br.com.autocompare.financeiro;

import br.com.autocompare.comum.EntidadeBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Simulação própria ou proposta recebida. Na simulação, {@code valorFinanciado} e {@code
 * valorParcela} ficam nulos (calculados na resposta). Na proposta, são os valores informados.
 */
@Entity
@Table(name = "registro_financeiro")
@Getter
@Setter
public class RegistroFinanceiro extends EntidadeBase {

  @Enumerated(EnumType.STRING)
  private TipoRegistro tipo;

  @Column(name = "instituicao_id")
  private UUID instituicaoId;

  @Column(name = "veiculo_id")
  private UUID veiculoId;

  @Column(name = "valor_veiculo")
  private BigDecimal valorVeiculo;

  @Column(name = "valor_entrada")
  private BigDecimal valorEntrada;

  @Column(name = "valor_financiado")
  private BigDecimal valorFinanciado;

  @Column(name = "taxa_juros_mensal")
  private BigDecimal taxaJurosMensal;

  @Column(name = "quantidade_parcelas")
  private Integer quantidadeParcelas;

  @Column(name = "valor_parcela")
  private BigDecimal valorParcela;

  @Enumerated(EnumType.STRING)
  private StatusProposta status;

  private String observacoes;
}
