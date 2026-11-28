package br.com.autocompare.veiculo;

import br.com.autocompare.comum.EntidadeBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "veiculo")
@Getter
@Setter
public class Veiculo extends EntidadeBase {

  private String marca;
  private String modelo;
  private String versao;
  private Integer ano;

  @Enumerated(EnumType.STRING)
  private Cambio cambio;

  @Enumerated(EnumType.STRING)
  private Combustivel combustivel;

  private Integer quilometragem;
  private String cor;

  @Column(name = "valor_anunciado")
  private BigDecimal valorAnunciado;

  private String vendedor;

  @Enumerated(EnumType.STRING)
  private EstadoVeiculo estado = EstadoVeiculo.DISPONIVEL;

  @Column(name = "link_anuncio")
  private String linkAnuncio;

  @Column(name = "valor_desejado")
  private BigDecimal valorDesejado;

  private String localizacao;

  @Enumerated(EnumType.STRING)
  @Column(name = "estado_conservacao")
  private EstadoConservacao estadoConservacao;

  @Enumerated(EnumType.STRING)
  @Column(name = "historico_manutencao")
  private HistoricoManutencao historicoManutencao;

  @Enumerated(EnumType.STRING)
  @Column(name = "historico_acidentes")
  private HistoricoAcidentes historicoAcidentes;

  @Column(name = "quantidade_proprietarios")
  private Integer quantidadeProprietarios;

  @Enumerated(EnumType.STRING)
  private Documentacao documentacao;

  private String observacoes;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "campos_automaticos", columnDefinition = "jsonb")
  private List<String> camposAutomaticos = new ArrayList<>();

  @Enumerated(EnumType.STRING)
  @Column(name = "anuncio_status")
  private AnuncioStatus anuncioStatus;

  @Column(name = "fipe_valor")
  private BigDecimal fipeValor;

  @Column(name = "fipe_mes_referencia")
  private String fipeMesReferencia;

  @Column(name = "fipe_consultado_em")
  private OffsetDateTime fipeConsultadoEm;

  /** "Marca Modelo Ano", usado no histórico. */
  public String descricao() {
    return marca + " " + modelo + " " + ano;
  }
}
