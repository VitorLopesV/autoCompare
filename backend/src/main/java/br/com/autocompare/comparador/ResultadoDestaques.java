package br.com.autocompare.comparador;

import java.util.List;
import java.util.UUID;

/**
 * Comparação com destaques: os critérios por categoria (valor {@code null} = "Não informado") e os
 * destaques calculados só com dados comparáveis.
 */
public record ResultadoDestaques(
    List<VeiculoResumo> veiculos, List<Categoria> categorias, List<Destaque> destaques) {

  public record VeiculoResumo(UUID id, String descricao) {}

  public record Categoria(String nome, List<Linha> criterios) {}

  public record Linha(String chave, String rotulo, List<Celula> valores) {}

  public record Celula(UUID veiculoId, Object valor) {}

  /** Veículos com a melhor condição no critério (empate destaca todos). */
  public record Destaque(String chave, String rotulo, List<UUID> veiculoIds) {}
}
