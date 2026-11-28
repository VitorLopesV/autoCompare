package br.com.autocompare.importacao;

import jakarta.validation.constraints.NotBlank;

public record ImportacaoRequisicao(@NotBlank(message = "Informe o link do anúncio.") String url) {}
