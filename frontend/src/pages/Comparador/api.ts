import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from '../../lib/api';

export type TipoComparacao = 'DESTAQUES' | 'PONTUACAO';
export type ModoPontuacao = 'PADRAO' | 'PERSONALIZADO';
export type Pesos = Record<string, number>;

export type Celula = { veiculoId: string; valor: string | number | null };
export type Linha = { chave: string; rotulo: string; valores: Celula[] };
export type Categoria = { nome: string; criterios: Linha[] };
export type Destaque = { chave: string; rotulo: string; veiculoIds: string[] };

export type ResultadoDestaques = {
  veiculos: { id: string; descricao: string }[];
  categorias: Categoria[];
  destaques: Destaque[];
};

export type CriterioAvaliado = {
  chave: string;
  rotulo: string;
  avaliado: boolean;
  valor: string | null;
  classificacao: string | null;
  pontos: number | null;
  pesoEfetivo: number | null;
  contribuicao: number | null;
};

export type ItemRanking = {
  veiculoId: string;
  descricao: string;
  /** `null` quando nenhum critério pôde ser avaliado. */
  posicao: number | null;
  nota: number | null;
  criterios: CriterioAvaliado[];
  naoInformados: string[];
};

export type ResultadoPontuacao = {
  modo: ModoPontuacao;
  /** Pesos usados, já normalizados (somam 100). */
  pesos: Pesos;
  ranking: ItemRanking[];
};

export type ComparacaoVeiculosResumo = {
  id: string;
  nome: string;
  tipo: TipoComparacao;
  criadoEm: string;
  quantidadeVeiculos: number;
};

export type ComparacaoVeiculos = Omit<ComparacaoVeiculosResumo, 'quantidadeVeiculos'> & {
  veiculoIds: string[];
  pesos: Pesos | null;
  resultado: ResultadoDestaques | ResultadoPontuacao;
};

export type PedidoSalvar = {
  nome: string;
  tipo: TipoComparacao;
  veiculoIds: string[];
  modo?: ModoPontuacao;
  pesos?: Pesos;
};

export function useCompararDestaques() {
  return useMutation({
    mutationFn: (veiculoIds: string[]) =>
      api.post<ResultadoDestaques>('/comparador/destaques', { veiculoIds }),
    meta: { silent: true },
  });
}

export function useCompararPontuacao() {
  return useMutation({
    mutationFn: (p: { veiculoIds: string[]; modo: ModoPontuacao; pesos?: Pesos }) =>
      api.post<ResultadoPontuacao>('/comparador/pontuacao', p),
    meta: { silent: true },
  });
}

export function useSalvarComparacaoVeiculos() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (p: PedidoSalvar) => api.post<ComparacaoVeiculos>('/comparacoes-veiculos', p),
    onSuccess: () => client.invalidateQueries({ queryKey: ['comparacoes-veiculos'] }),
    meta: { silent: true },
  });
}

export function useComparacoesVeiculos(ativo = true) {
  return useQuery({
    queryKey: ['comparacoes-veiculos', 'lista'],
    queryFn: () => api.get<ComparacaoVeiculosResumo[]>('/comparacoes-veiculos'),
    enabled: ativo,
  });
}

export function useComparacaoVeiculos(id: string | null) {
  return useQuery({
    queryKey: ['comparacoes-veiculos', 'detalhe', id],
    queryFn: () => api.get<ComparacaoVeiculos>(`/comparacoes-veiculos/${id}`),
    enabled: id !== null,
  });
}

export function useExcluirComparacaoVeiculos() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => api.delete<void>(`/comparacoes-veiculos/${id}`),
    onSuccess: () => client.invalidateQueries({ queryKey: ['comparacoes-veiculos'] }),
    meta: { silent: true },
  });
}
