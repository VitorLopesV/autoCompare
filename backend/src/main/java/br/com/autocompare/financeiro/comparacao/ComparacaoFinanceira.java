package br.com.autocompare.financeiro.comparacao;

import br.com.autocompare.comum.EntidadeBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Comparação financeira salva, com a cópia dos valores do momento em {@code dados}. */
@Entity
@Table(name = "comparacao_financeira")
@Getter
@Setter
public class ComparacaoFinanceira extends EntidadeBase {

  private String nome;

  @Column(name = "quantidade_registros")
  private Integer quantidadeRegistros;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(columnDefinition = "jsonb")
  private Map<String, Object> dados;
}
