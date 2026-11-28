package br.com.autocompare.veiculo;

import jakarta.validation.constraints.NotNull;

/** Corpo de {@code PATCH /api/veiculos/{id}/estado}. */
public record EstadoRequisicao(@NotNull(message = "Informe o estado.") EstadoVeiculo estado) {}
