package br.com.autocompare.financeiro.comparacao;

import br.com.autocompare.financeiro.RegistroResposta.Resumo;
import br.com.autocompare.financeiro.TipoRegistro;
import java.util.UUID;

/**
 * Um registro na comparação, com os indicadores da seção 4.10. Campo {@code null} = "Não
 * informado".
 */
public record ItemComparacao(
    UUID registroId,
    TipoRegistro tipo,
    Resumo veiculo,
    Resumo instituicao,
    Valor valorVeiculo,
    Valor valorEntrada,
    Valor valorFinanciado,
    Valor taxaJurosMensal,
    Valor quantidadeParcelas,
    Valor valorParcela,
    Valor totalParcelas,
    Valor totalDesembolsado,
    Valor totalJuros) {}
