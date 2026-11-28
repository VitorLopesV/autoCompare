package br.com.autocompare.financeiro;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InstituicaoEntrada(
    @NotBlank(message = "Informe o nome da instituição.")
        @Size(max = 160, message = "Use até 160 caracteres.")
        String nome,
    @Size(max = 80, message = "Use até 80 caracteres.") String tipo,
    String observacoes) {}
