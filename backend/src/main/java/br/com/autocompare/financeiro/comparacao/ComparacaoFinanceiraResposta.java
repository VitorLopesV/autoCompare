package br.com.autocompare.financeiro.comparacao;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** Comparação salva, com os valores do momento em que foi salva. */
public record ComparacaoFinanceiraResposta(
    UUID id,
    String nome,
    OffsetDateTime criadoEm,
    int quantidadeRegistros,
    List<ItemComparacao> itens,
    List<Destaque> destaques) {}
