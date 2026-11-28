package br.com.autocompare.comparador;

import java.math.BigDecimal;

/** Critérios da pontuação, com o peso padrão da seção 5.6 do README. */
public enum Criterio {
  DOCUMENTACAO("Documentação", 20),
  ESTADO_CONSERVACAO("Estado de conservação", 20),
  HISTORICO_ACIDENTES("Histórico de acidentes", 15),
  HISTORICO_MANUTENCAO("Histórico de manutenção", 15),
  PROPRIETARIOS("Quantidade de proprietários", 10),
  PRECO_FIPE("Preço em relação à FIPE", 10),
  QUILOMETRAGEM("Quilometragem", 5),
  ANO("Ano do veículo", 5);

  private final String rotulo;
  private final BigDecimal pesoPadrao;

  Criterio(String rotulo, int pesoPadrao) {
    this.rotulo = rotulo;
    this.pesoPadrao = BigDecimal.valueOf(pesoPadrao);
  }

  public String rotulo() {
    return rotulo;
  }

  public BigDecimal pesoPadrao() {
    return pesoPadrao;
  }
}
