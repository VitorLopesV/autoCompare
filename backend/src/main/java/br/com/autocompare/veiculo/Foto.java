package br.com.autocompare.veiculo;

import br.com.autocompare.comum.EntidadeBase;
import br.com.autocompare.comum.OrigemDado;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** Metadados de uma foto; o arquivo fica no disco, em {@code FOTOS_DIR}. */
@Entity
@Table(name = "foto")
@Getter
@Setter
public class Foto extends EntidadeBase {

  @Column(name = "veiculo_id")
  private UUID veiculoId;

  @Column(name = "nome_original")
  private String nomeOriginal;

  private String arquivo;

  @Column(name = "tipo_conteudo")
  private String tipoConteudo;

  @Column(name = "tamanho_bytes")
  private Long tamanhoBytes;

  private Integer ordem = 0;

  @Enumerated(EnumType.STRING)
  private OrigemDado origem = OrigemDado.USUARIO;
}
