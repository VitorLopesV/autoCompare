import { useMemo, useState } from 'react';
import { Button } from '../../../components/Button';
import { EmptyState, ErrorState, ListSkeleton } from '../../../components/Feedback';
import { Select, TextInput } from '../../../components/Field';
import { Segmented } from '../../../components/Controls';
import { errorMessage } from '../../../lib/api';
import { descricaoVeiculo } from '../labels';
import type { Veiculo } from '../types';
import { useHistorico, HISTORICO_SEM_FILTRO, type FiltrosHistorico } from './api';
import { EventoItem } from './EventoItem';

type Props = {
  /** Veículos conhecidos, para o filtro por veículo. */
  veiculos: Veiculo[];
  onAbrirVeiculo: (veiculoId: string) => void;
};

/** Histórico geral de alterações de todos os veículos: filtros combináveis e "Carregar mais". */
export function HistoricoGeral({ veiculos, onAbrirVeiculo }: Props) {
  const [filtros, setFiltros] = useState<FiltrosHistorico>(HISTORICO_SEM_FILTRO);
  const consulta = useHistorico(filtros);
  const eventos = useMemo(
    () => consulta.data?.pages.flatMap((p) => p.itens) ?? [],
    [consulta.data],
  );
  const filtrando = Object.values(filtros).some(Boolean);
  const alterar = (parcial: Partial<FiltrosHistorico>) => setFiltros((f) => ({ ...f, ...parcial }));

  return (
    <section className="card hist-card" aria-label="Histórico geral">
      <header className="hist-head">
        <h2 className="t-card">Histórico</h2>
        <Segmented
          label="Origem da alteração"
          value={filtros.origem || 'TODAS'}
          onChange={(v) => alterar({ origem: v === 'TODAS' ? '' : v })}
          options={[
            { value: 'TODAS', label: 'Todas' },
            { value: 'MANUAL', label: 'Manual' },
            { value: 'BOT', label: 'Bot' },
          ]}
        />
        <div className="hist-sel">
          <TextInput
            type="date"
            aria-label="Data inicial"
            inputSize="sm"
            value={filtros.de}
            max={filtros.ate || undefined}
            active={Boolean(filtros.de)}
            onChange={(e) => alterar({ de: e.target.value })}
          />
          <TextInput
            type="date"
            aria-label="Data final"
            inputSize="sm"
            value={filtros.ate}
            min={filtros.de || undefined}
            active={Boolean(filtros.ate)}
            onChange={(e) => alterar({ ate: e.target.value })}
          />
        </div>
        <Select
          aria-label="Veículo"
          inputSize="sm"
          value={filtros.veiculoId}
          active={Boolean(filtros.veiculoId)}
          onChange={(e) => alterar({ veiculoId: e.target.value })}
        >
          <option value="">Todos os veículos</option>
          {veiculos.map((v) => (
            <option key={v.id} value={v.id}>
              {descricaoVeiculo(v)}
            </option>
          ))}
        </Select>
        {filtrando && (
          <Button size="sm" variant="ghost" onClick={() => setFiltros(HISTORICO_SEM_FILTRO)}>
            Limpar filtros
          </Button>
        )}
      </header>

      <div className="hist-body">
        {consulta.isPending ? (
          <ListSkeleton rows={4} />
        ) : consulta.isError ? (
          <ErrorState
            title="Não foi possível carregar o histórico"
            message={errorMessage(consulta.error)}
            onRetry={() => void consulta.refetch()}
            retrying={consulta.isFetching}
          />
        ) : eventos.length === 0 ? (
          <EmptyState
            icon="history"
            title={filtrando ? 'Nada com esses filtros' : 'Sem alterações'}
          >
            {filtrando
              ? 'Mude ou limpe os filtros para ver outras alterações.'
              : 'As alterações dos seus veículos, feitas por você ou pelo sistema, aparecem aqui.'}
          </EmptyState>
        ) : (
          <>
            <ol className="tl">
              {eventos.map((e) => (
                <EventoItem key={e.id} evento={e} onAbrirVeiculo={onAbrirVeiculo} />
              ))}
            </ol>
            {consulta.hasNextPage && (
              <Button
                block
                variant="ghost"
                onClick={() => void consulta.fetchNextPage()}
                loading={consulta.isFetchingNextPage}
              >
                Carregar mais
              </Button>
            )}
          </>
        )}
      </div>
    </section>
  );
}
