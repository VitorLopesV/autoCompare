import { useCallback, useMemo } from 'react';
import { useSearchParams } from 'react-router-dom';
import { VEHICLE_STATES, type VehicleState } from '../../components/Badge';
import type { FiltrosVeiculos } from './api';

export type Modo = 'cards' | 'tabela';

const ESTADOS = Object.keys(VEHICLE_STATES) as VehicleState[];

export const ORDENS = [
  { value: '', label: 'Mais recentes' },
  { value: 'valorAnunciado,asc', label: 'Menor preço' },
  { value: 'valorAnunciado,desc', label: 'Maior preço' },
  { value: 'ano,desc', label: 'Ano: mais novo' },
  { value: 'ano,asc', label: 'Ano: mais antigo' },
  { value: 'quilometragem,asc', label: 'Menor quilometragem' },
  { value: 'quilometragem,desc', label: 'Maior quilometragem' },
] as const;

/**
 * Filtros, ordem, página e modo (cards ou tabela) moram no endereço
 * (`?estado=DISPONIVEL&modo=tabela`): recarregar a página mantém a tela.
 */
export function useListaParams() {
  const [params, setParams] = useSearchParams();

  const filtros: FiltrosVeiculos = useMemo(
    () => ({
      estado: params
        .getAll('estado')
        .filter((e): e is VehicleState => ESTADOS.includes(e as VehicleState)),
      marca: params.get('marca') ?? '',
      modelo: params.get('modelo') ?? '',
      anoMin: params.get('anoMin') ?? '',
      anoMax: params.get('anoMax') ?? '',
      precoMin: params.get('precoMin') ?? '',
      precoMax: params.get('precoMax') ?? '',
      sort: ORDENS.some((o) => o.value === params.get('ordem')) ? (params.get('ordem') ?? '') : '',
      page: Math.max(0, Number(params.get('pagina') ?? 0) || 0),
    }),
    [params],
  );
  const modo: Modo = params.get('modo') === 'tabela' ? 'tabela' : 'cards';
  const detalhes = params.get('veiculo');

  const alterar = useCallback(
    (
      mudancas: Partial<Record<string, string | string[] | null>>,
      opts: { manterPagina?: boolean } = {},
    ) => {
      setParams(
        (atual) => {
          const novo = new URLSearchParams(atual);
          for (const [chave, valor] of Object.entries(mudancas)) {
            novo.delete(chave);
            const lista = Array.isArray(valor) ? valor : valor ? [valor] : [];
            lista.forEach((v) => novo.append(chave, v));
          }
          if (!opts.manterPagina) novo.delete('pagina');
          return novo;
        },
        { replace: true },
      );
    },
    [setParams],
  );

  return {
    filtros,
    modo,
    detalhes,
    alterar,
    limpar: () =>
      alterar({
        estado: null,
        marca: null,
        modelo: null,
        anoMin: null,
        anoMax: null,
        precoMin: null,
        precoMax: null,
      }),
    irParaPagina: (pagina: number) =>
      alterar({ pagina: pagina > 0 ? String(pagina) : null }, { manterPagina: true }),
    abrirDetalhes: (id: string | null) => alterar({ veiculo: id }, { manterPagina: true }),
    temFiltro:
      filtros.estado.length > 0 ||
      Boolean(
        filtros.marca ||
        filtros.modelo ||
        filtros.anoMin ||
        filtros.anoMax ||
        filtros.precoMin ||
        filtros.precoMax,
      ),
  };
}
