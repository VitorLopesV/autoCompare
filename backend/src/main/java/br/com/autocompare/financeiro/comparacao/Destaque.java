package br.com.autocompare.financeiro.comparacao;

import java.util.List;
import java.util.UUID;

/** Registros com o melhor valor do indicador (empate traz mais de um id). */
public record Destaque(IndicadorDestaque indicador, List<UUID> registroIds) {}
