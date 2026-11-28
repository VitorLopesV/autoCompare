package br.com.autocompare.financeiro;

import jakarta.validation.constraints.NotNull;

public record StatusRequisicao(@NotNull(message = "Informe o status.") StatusProposta status) {}
