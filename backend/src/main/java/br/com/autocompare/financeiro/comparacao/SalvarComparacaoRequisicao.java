package br.com.autocompare.financeiro.comparacao;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public record SalvarComparacaoRequisicao(
    @NotBlank(message = "Dê um nome para a comparação.")
        @Size(max = 160, message = "Use até 160 caracteres.")
        String nome,
    @NotNull(message = "Selecione os registros para comparar.")
        @Size(min = 2, message = "Selecione pelo menos 2 registros para comparar.")
        List<@NotNull(message = "Registro inválido.") UUID> registroIds) {}
