import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from '../../lib/api';
import { toQuery, type Pagina } from '../../lib/paging';
import type {
  Instituicao,
  InstituicaoEntrada,
  Registro,
  RegistroEntrada,
  StatusProposta,
  TipoRegistro,
} from './types';

export type FiltrosRegistros = {
  tipo: TipoRegistro | '';
  instituicaoId: string;
  status: StatusProposta | '';
  veiculoId: string;
  page: number;
};

export const REGISTROS_POR_PAGINA = 20;

export function useRegistrosFinanceiros(filtros: FiltrosRegistros) {
  return useQuery({
    queryKey: ['registros', 'lista', filtros],
    queryFn: () =>
      api.get<Pagina<Registro>>(
        `/registros-financeiros${toQuery({ ...filtros, size: REGISTROS_POR_PAGINA })}`,
      ),
    placeholderData: keepPreviousData,
  });
}

/** Cadastra (sem `id`) ou edita (com `id`). Erros de campo são tratados pelo formulário. */
export function useSalvarRegistro() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: ({ id, entrada }: { id?: string; entrada: RegistroEntrada }) =>
      id
        ? api.put<Registro>(`/registros-financeiros/${id}`, entrada)
        : api.post<Registro>('/registros-financeiros', entrada),
    onSuccess: () => client.invalidateQueries({ queryKey: ['registros'] }),
    meta: { silent: true },
  });
}

export function useDuplicarRegistro() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => api.post<Registro>(`/registros-financeiros/${id}/duplicar`),
    onSuccess: () => client.invalidateQueries({ queryKey: ['registros'] }),
  });
}

export function useExcluirRegistro() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => api.delete(`/registros-financeiros/${id}`),
    onSuccess: () => client.invalidateQueries({ queryKey: ['registros'] }),
  });
}

export function useTrocarStatus() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: ({ id, status }: { id: string; status: StatusProposta }) =>
      api.patch<Registro>(`/registros-financeiros/${id}/status`, { status }),
    onSuccess: () => client.invalidateQueries({ queryKey: ['registros'] }),
  });
}

/** `veiculoId` nulo remove o vínculo. */
export function useVincularVeiculo() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: ({ id, veiculoId }: { id: string; veiculoId: string | null }) =>
      api.put<Registro>(`/registros-financeiros/${id}/veiculo`, { veiculoId }),
    onSuccess: () => client.invalidateQueries({ queryKey: ['registros'] }),
  });
}

export function useInstituicoes() {
  return useQuery({
    queryKey: ['instituicoes'],
    queryFn: () => api.get<Instituicao[]>('/instituicoes'),
  });
}

export function useSalvarInstituicao() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: ({ id, entrada }: { id?: string; entrada: InstituicaoEntrada }) =>
      id
        ? api.put<Instituicao>(`/instituicoes/${id}`, entrada)
        : api.post<Instituicao>('/instituicoes', entrada),
    onSuccess: () =>
      Promise.all([
        client.invalidateQueries({ queryKey: ['instituicoes'] }),
        client.invalidateQueries({ queryKey: ['registros'] }),
      ]),
    meta: { silent: true },
  });
}
