package br.com.autocompare.veiculo;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/**
 * Dados de cadastro/edição de veículo. A mesma validação vale para o cadastro manual e para a
 * importação por link (que conclui o cadastro por este mesmo formato).
 */
public record VeiculoEntrada(
    @NotBlank(message = "Informe a marca.") @Size(max = 80, message = "Use até 80 caracteres.")
        String marca,
    @NotBlank(message = "Informe o modelo.") @Size(max = 120, message = "Use até 120 caracteres.")
        String modelo,
    @Size(max = 120, message = "Use até 120 caracteres.") String versao,
    @NotNull(message = "Informe o ano.")
        @Min(value = 1900, message = "Ano inválido.")
        @Max(value = 2100, message = "Ano inválido.")
        Integer ano,
    @NotNull(message = "Informe o câmbio.") Cambio cambio,
    @NotNull(message = "Informe o combustível.") Combustivel combustivel,
    @NotNull(message = "Informe a quilometragem.")
        @Min(value = 0, message = "A quilometragem não pode ser negativa.")
        Integer quilometragem,
    @NotBlank(message = "Informe a cor.") @Size(max = 40, message = "Use até 40 caracteres.")
        String cor,
    @NotNull(message = "Informe o valor anunciado.")
        @Positive(message = "O valor anunciado deve ser maior que zero.")
        @Digits(integer = 12, fraction = 2, message = "Use no máximo 2 casas decimais.")
        BigDecimal valorAnunciado,
    @NotBlank(message = "Informe o nome do vendedor ou da empresa.")
        @Size(max = 160, message = "Use até 160 caracteres.")
        String vendedor,
    @Size(max = 1000, message = "Use até 1000 caracteres.") String linkAnuncio,
    @Positive(message = "O valor desejado deve ser maior que zero.")
        @Digits(integer = 12, fraction = 2, message = "Use no máximo 2 casas decimais.")
        BigDecimal valorDesejado,
    @Size(max = 160, message = "Use até 160 caracteres.") String localizacao,
    EstadoConservacao estadoConservacao,
    HistoricoManutencao historicoManutencao,
    HistoricoAcidentes historicoAcidentes,
    @Min(value = 1, message = "Informe 1 ou mais proprietários.") Integer quantidadeProprietarios,
    Documentacao documentacao,
    String observacoes,
    List<String> camposAutomaticos,
    List<String> fotosImportadas) {}
