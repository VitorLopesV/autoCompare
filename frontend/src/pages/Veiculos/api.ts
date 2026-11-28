import {
  keepPreviousData,
  useMutation,
  useQuery,
  useQueryClient,
  type QueryClient,
} from '@tanstack/react-query';
import type { VehicleState } from '../../components/Badge';
import { api } from '../../lib/api';
import { toQuery, type Pagina } from '../../lib/paging';
import type { Foto, ImportacaoResposta, Veiculo, VeiculoEntrada } from './types';

export type FiltrosVeiculos = {
  estado: VehicleState[];
  marca: string;
  modelo: string;
  anoMin: string;
  anoMax: string;
  precoMin: string;
  precoMax: string;
  /** `campo,asc|desc`; vazio = mais recentes primeiro. */
  sort: string;
  page: number;
};

export const FILTROS_VAZIOS: FiltrosVeiculos = {
  estado: [],
  marca: '',
  modelo: '',
  anoMin: '',
  anoMax: '',
  precoMin: '',
  precoMax: '',
  sort: '',
  page: 0,
};

export const TAMANHO_PAGINA = 12;

/** Depois de qualquer alteração em veículos, a lista, os detalhes e o histórico geral recarregam. */
export function recarregarVeiculos(client: QueryClient) {
  return Promise.all([
    client.invalidateQueries({ queryKey: ['veiculos'] }),
    client.invalidateQueries({ queryKey: ['historico'] }),
  ]);
}

export function useVeiculos(filtros: FiltrosVeiculos) {
  return useQuery({
    queryKey: ['veiculos', 'lista', filtros],
    queryFn: () =>
      api.get<Pagina<Veiculo>>(
        `/veiculos${toQuery({
          estado: filtros.estado,
          marca: filtros.marca.trim(),
          modelo: filtros.modelo.trim(),
          anoMin: filtros.anoMin,
          anoMax: filtros.anoMax,
          precoMin: filtros.precoMin,
          precoMax: filtros.precoMax,
          sort: filtros.sort,
          page: filtros.page,
          size: TAMANHO_PAGINA,
        })}`,
      ),
    placeholderData: keepPreviousData,
  });
}

export function useVeiculo(id: string | null) {
  return useQuery({
    queryKey: ['veiculos', 'detalhe', id],
    queryFn: () => api.get<Veiculo>(`/veiculos/${id}`),
    enabled: id !== null,
  });
}

/** Cadastra (sem `id`) ou edita (com `id`). Os erros de campo são tratados pelo formulário. */
export function useSalvarVeiculo() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: ({ id, entrada }: { id?: string; entrada: VeiculoEntrada }) =>
      id ? api.put<Veiculo>(`/veiculos/${id}`, entrada) : api.post<Veiculo>('/veiculos', entrada),
    onSuccess: () => recarregarVeiculos(client),
    meta: { silent: true },
  });
}

export function useTrocarEstado() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: ({ id, estado }: { id: string; estado: VehicleState }) =>
      api.patch<Veiculo>(`/veiculos/${id}/estado`, { estado }),
    onSuccess: () => recarregarVeiculos(client),
  });
}

export function useExcluirVeiculo() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => api.delete(`/veiculos/${id}`),
    onSuccess: () => recarregarVeiculos(client),
  });
}

/** Lê um anúncio e devolve um rascunho: nada é salvo. O erro é tratado pela janela de importação. */
export function useImportarAnuncio() {
  return useMutation({
    mutationFn: (url: string) => api.post<ImportacaoResposta>('/importacoes', { url }),
    meta: { silent: true },
  });
}

export function useFotos(veiculoId: string | null) {
  return useQuery({
    queryKey: ['veiculos', 'fotos', veiculoId],
    queryFn: () => api.get<Foto[]>(`/veiculos/${veiculoId}/fotos`),
    enabled: veiculoId !== null,
  });
}

export function useEnviarFotos(veiculoId: string) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (arquivos: File[]) => {
      const form = new FormData();
      arquivos.forEach((a) => form.append('arquivos', a));
      return api.post<Foto[]>(`/veiculos/${veiculoId}/fotos`, form);
    },
    onSuccess: () => client.invalidateQueries({ queryKey: ['veiculos'] }),
  });
}

export function useRemoverFoto(veiculoId: string) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (fotoId: string) => api.delete(`/veiculos/${veiculoId}/fotos/${fotoId}`),
    onSuccess: () => client.invalidateQueries({ queryKey: ['veiculos'] }),
  });
}

/** Todos os veículos (até 100), para escolher em seletores (vínculo financeiro, comparador). */
export function useTodosVeiculos() {
  return useQuery({
    queryKey: ['veiculos', 'todos'],
    queryFn: () => api.get<Pagina<Veiculo>>(`/veiculos${toQuery({ size: 100 })}`),
  });
}
