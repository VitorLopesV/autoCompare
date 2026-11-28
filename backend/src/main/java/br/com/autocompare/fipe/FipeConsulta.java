package br.com.autocompare.fipe;

import java.math.BigDecimal;

/** Resultado de uma consulta: valor FIPE e o mês de referência no formato {@code 2026-11}. */
public record FipeConsulta(BigDecimal valor, String mesReferencia) {}
