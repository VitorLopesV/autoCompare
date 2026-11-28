package br.com.autocompare.financeiro;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Cadastro/edição de simulação própria ou proposta recebida. As regras que dependem do {@code tipo}
 * (campos obrigatórios de cada um) são conferidas no serviço.
 */
public record RegistroEntrada(
    @NotNull(message = "Informe o tipo: SIMULACAO ou PROPOSTA.") TipoRegistro tipo,
    UUID instituicaoId,
    UUID veiculoId,
    @NotNull(message = "Informe o valor do veículo.")
        @Positive(message = "O valor do veículo deve ser maior que zero.")
        @Digits(integer = 12, fraction = 2, message = "Use no máximo 2 casas decimais.")
        BigDecimal valorVeiculo,
    @NotNull(message = "Informe o valor de entrada.")
        @PositiveOrZero(message = "A entrada não pode ser negativa.")
        @Digits(integer = 12, fraction = 2, message = "Use no máximo 2 casas decimais.")
        BigDecimal valorEntrada,
    @Positive(message = "O valor financiado deve ser maior que zero.")
        @Digits(integer = 12, fraction = 2, message = "Use no máximo 2 casas decimais.")
        BigDecimal valorFinanciado,
    @PositiveOrZero(message = "A taxa não pode ser negativa.")
        @Digits(integer = 3, fraction = 6, message = "Use no máximo 6 casas decimais.")
        BigDecimal taxaJurosMensal,
    @NotNull(message = "Informe a quantidade de parcelas.")
        @Positive(message = "A quantidade de parcelas deve ser maior que zero.")
        Integer quantidadeParcelas,
    @Positive(message = "O valor da parcela deve ser maior que zero.")
        @Digits(integer = 12, fraction = 2, message = "Use no máximo 2 casas decimais.")
        BigDecimal valorParcela,
    StatusProposta status,
    String observacoes) {}
