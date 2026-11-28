package br.com.autocompare.financeiro;

import br.com.autocompare.comum.EntidadeBase;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "instituicao_financeira")
@Getter
@Setter
public class InstituicaoFinanceira extends EntidadeBase {

  private String nome;
  private String tipo;
  private String observacoes;
}
