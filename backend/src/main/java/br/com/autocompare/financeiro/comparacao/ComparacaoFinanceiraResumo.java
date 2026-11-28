package br.com.autocompare.financeiro.comparacao;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ComparacaoFinanceiraResumo(
    UUID id, String nome, OffsetDateTime criadoEm, int quantidadeRegistros) {}
