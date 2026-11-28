import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from '../../../lib/api';
import type { Resumo, TipoRegistro } from '../types';

export type OrigemValor = 'INFORMADO' | 'CALCULADO';
/** Indicador com a origem do valor; `null` = "Não informado". */
export type Valor = { valor: number; origem: OrigemValor } | null;

export type ItemComparacao = {
  registroId: string;
  tipo: TipoRegistro;
  veiculo: Resumo | null;
  instituicao: Resumo | null;
  valorVeiculo: Valor;
  valorEntrada: Valor;
  valorFinanciado: Valor;
  taxaJurosMensal: Valor;
  quantidadeParcelas: Valor;
  valorParcela: Valor;
  totalParcelas: Valor;
  totalDesembolsado: Valor;
  totalJuros: Valor;
};

export type IndicadorDestaque =
  'MENOR_PARCELA' | 'MENOR_ENTRADA' | 'MENOR_DESEMBOLSO_TOTAL' | 'MENOR_JUROS' | 'MENOR_PRAZO';

export type Destaque = { indicador: IndicadorDestaque; registroIds: string[] };

export type ResultadoComparacao = { itens: ItemComparacao[]; destaques: Destaque[] };

export type ComparacaoSalva = ResultadoComparacao & {
  id: string;
  nome: string;
  criadoEm: string;
  quantidadeRegistros: number;
};

export type ComparacaoSalvaResumo = {
  id: string;
  nome: string;
  criadoEm: string;
  quantidadeRegistros: number;
};

/** Compara registros sem salvar. Só roda com 2 ou mais ids. */
export function useCompararRegistros(registroIds: string[], ativo = true) {
  return useQuery({
    queryKey: ['comparacao-financeira', 'calculo', registroIds],
    queryFn: () =>
      api.post<ResultadoComparacao>('/comparacoes-financeiras/calcular', { registroIds }),
    enabled: ativo && registroIds.length >= 2,
    staleTime: 0,
    gcTime: 0,
  });
}

export function useSalvarComparacao() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (corpo: { nome: string; registroIds: string[] }) =>
      api.post<ComparacaoSalva>('/comparacoes-financeiras', corpo),
    onSuccess: () => client.invalidateQueries({ queryKey: ['comparacoes-financeiras'] }),
    meta: { silent: true },
  });
}

export function useComparacoesFinanceiras(ativo = true) {
  return useQuery({
    queryKey: ['comparacoes-financeiras', 'lista'],
    queryFn: () => api.get<ComparacaoSalvaResumo[]>('/comparacoes-financeiras'),
    enabled: ativo,
  });
}

export function useComparacaoFinanceira(id: string | null) {
  return useQuery({
    queryKey: ['comparacoes-financeiras', 'detalhe', id],
    queryFn: () => api.get<ComparacaoSalva>(`/comparacoes-financeiras/${id}`),
    enabled: id !== null,
  });
}
