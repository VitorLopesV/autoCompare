import { keepPreviousData, useInfiniteQuery, useQuery } from '@tanstack/react-query';
import { api } from '../../../lib/api';
import { toQuery, type Pagina } from '../../../lib/paging';
import type { EventoHistorico, OrigemAlteracao } from '../types';

export type FiltrosHistorico = {
  origem: OrigemAlteracao | '';
  /** Datas `AAAA-MM-DD`. */
  de: string;
  ate: string;
  veiculoId: string;
};

export const HISTORICO_SEM_FILTRO: FiltrosHistorico = {
  origem: '',
  de: '',
  ate: '',
  veiculoId: '',
};

const TAMANHO = 20;

/** Histórico geral, carregado aos poucos ("Carregar mais"). Recarrega via `['historico']`. */
export function useHistorico(filtros: FiltrosHistorico) {
  return useInfiniteQuery({
    queryKey: ['historico', 'geral', filtros],
    initialPageParam: 0,
    queryFn: ({ pageParam }) =>
      api.get<Pagina<EventoHistorico>>(
        `/historico${toQuery({ ...filtros, page: pageParam, size: TAMANHO })}`,
      ),
    getNextPageParam: (ultima) =>
      (ultima.pagina + 1) * ultima.tamanho < ultima.total ? ultima.pagina + 1 : undefined,
    placeholderData: keepPreviousData,
  });
}

/** Histórico de um veículo; `origem` vazio = todas. */
export function useHistoricoVeiculo(veiculoId: string | null, origem: OrigemAlteracao | '') {
  return useQuery({
    queryKey: ['historico', 'veiculo', veiculoId, origem],
    queryFn: () =>
      api.get<Pagina<EventoHistorico>>(
        `/veiculos/${veiculoId}/historico${toQuery({ origem, size: 50 })}`,
      ),
    enabled: veiculoId !== null,
  });
}
