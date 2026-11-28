package br.com.autocompare.comum;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** Base de todas as entidades: id UUID, {@code criado_em} e {@code atualizado_em}. */
@MappedSuperclass
@Getter
@Setter
public abstract class EntidadeBase {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "criado_em", nullable = false, updatable = false)
  private OffsetDateTime criadoEm;

  @Column(name = "atualizado_em", nullable = false)
  private OffsetDateTime atualizadoEm;

  @PrePersist
  void aoCriar() {
    OffsetDateTime agora = OffsetDateTime.now();
    if (criadoEm == null) {
      criadoEm = agora;
    }
    atualizadoEm = agora;
  }

  @PreUpdate
  void aoAtualizar() {
    atualizadoEm = OffsetDateTime.now();
  }
}
