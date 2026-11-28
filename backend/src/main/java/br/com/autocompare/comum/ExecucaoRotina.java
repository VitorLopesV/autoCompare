package br.com.autocompare.comum;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Registra quando cada rotina automática rodou pela última vez. */
@Entity
@Table(name = "execucao_rotina")
@Getter
@Setter
@NoArgsConstructor
public class ExecucaoRotina {

  @Id private String nome;

  @Column(name = "ultima_execucao", nullable = false)
  private OffsetDateTime ultimaExecucao;

  @Column(name = "criado_em", nullable = false, updatable = false)
  private OffsetDateTime criadoEm = OffsetDateTime.now();

  @Column(name = "atualizado_em", nullable = false)
  private OffsetDateTime atualizadoEm = OffsetDateTime.now();

  public ExecucaoRotina(String nome, OffsetDateTime ultimaExecucao) {
    this.nome = nome;
    this.ultimaExecucao = ultimaExecucao;
  }
}
