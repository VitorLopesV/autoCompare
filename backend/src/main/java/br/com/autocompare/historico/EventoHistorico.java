package br.com.autocompare.historico;

import br.com.autocompare.comum.EntidadeBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "evento_historico")
@Getter
@Setter
public class EventoHistorico extends EntidadeBase {

  /** Fica nulo quando o veículo é excluído; o evento continua existindo. */
  @Column(name = "veiculo_id")
  private UUID veiculoId;

  @Column(name = "veiculo_descricao")
  private String veiculoDescricao;

  private String campo;

  @Column(name = "valor_anterior")
  private String valorAnterior;

  @Column(name = "novo_valor")
  private String novoValor;

  @Enumerated(EnumType.STRING)
  private OrigemAlteracao origem;

  @Column(name = "ocorrido_em")
  private OffsetDateTime ocorridoEm = OffsetDateTime.now();
}
