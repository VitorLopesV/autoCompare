package br.com.autocompare.comparador;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Corpos das requisições do Comparador. */
public final class ComparadorRequisicoes {

  private ComparadorRequisicoes() {}

  public record Destaques(
      @NotNull(message = "Selecione os veículos para comparar.")
          @Size(min = 2, message = "Selecione pelo menos 2 veículos para comparar.")
          List<@NotNull(message = "Veículo inválido.") UUID> veiculoIds) {}

  /** {@code modo} vazio = PADRAO. {@code pesos} só vale no modo PERSONALIZADO. */
  public record Pontuacao(
      @NotNull(message = "Selecione os veículos para comparar.")
          @Size(min = 2, message = "Selecione pelo menos 2 veículos para comparar.")
          List<@NotNull(message = "Veículo inválido.") UUID> veiculoIds,
      ModoPontuacao modo,
      Map<String, BigDecimal> pesos) {}

  public record Salvar(
      @NotBlank(message = "Dê um nome para a comparação.")
          @Size(max = 160, message = "Use até 160 caracteres.")
          String nome,
      @NotNull(message = "Escolha o tipo de comparação.") TipoComparacao tipo,
      @NotNull(message = "Selecione os veículos para comparar.")
          @Size(min = 2, message = "Selecione pelo menos 2 veículos para comparar.")
          List<@NotNull(message = "Veículo inválido.") UUID> veiculoIds,
      ModoPontuacao modo,
      Map<String, BigDecimal> pesos) {}
}
