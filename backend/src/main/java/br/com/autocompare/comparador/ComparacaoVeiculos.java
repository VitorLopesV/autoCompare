package br.com.autocompare.comparador;

import br.com.autocompare.comum.EntidadeBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Comparação de veículos salva, com a cópia dos dados do momento em {@code dados}. */
@Entity
@Table(name = "comparacao_veiculos")
@Getter
@Setter
public class ComparacaoVeiculos extends EntidadeBase {

  private String nome;

  @Enumerated(EnumType.STRING)
  private TipoComparacao tipo;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "veiculo_ids", columnDefinition = "jsonb")
  private List<String> veiculoIds;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(columnDefinition = "jsonb")
  private Map<String, Object> pesos;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(columnDefinition = "jsonb")
  private Map<String, Object> dados;
}
