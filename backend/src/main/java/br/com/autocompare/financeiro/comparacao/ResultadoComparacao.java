package br.com.autocompare.financeiro.comparacao;

import java.util.List;

/** Indicadores de cada registro e os destaques por indicador. Sem vencedor geral. */
public record ResultadoComparacao(List<ItemComparacao> itens, List<Destaque> destaques) {}
