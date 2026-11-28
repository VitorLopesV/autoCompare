import { Button } from '../../components/Button';
import { Select } from '../../components/Field';
import { descricaoVeiculo } from '../Veiculos/labels';
import type { Veiculo } from '../Veiculos/types';
import type { FiltrosRegistros as Filtros } from './api';
import { STATUS_PROPOSTA, TIPOS, type Instituicao } from './types';

/** Filtros combináveis da lista: tipo, instituição, status e veículo. */
export function FiltrosRegistros({
  filtros,
  instituicoes,
  veiculos,
  onAlterar,
  onLimpar,
}: {
  filtros: Filtros;
  instituicoes: Instituicao[];
  veiculos: Veiculo[];
  onAlterar: (mudancas: Partial<Record<keyof Filtros, string | null>>) => void;
  onLimpar: () => void;
}) {
  const ativo = Boolean(
    filtros.tipo || filtros.instituicaoId || filtros.status || filtros.veiculoId,
  );
  return (
    <div className="filters card filters-veiculos" role="search" aria-label="Filtros do Financeiro">
      <div className="filtros-linha">
        <Select
          aria-label="Tipo"
          inputSize="sm"
          value={filtros.tipo}
          active={Boolean(filtros.tipo)}
          onChange={(e) => onAlterar({ tipo: e.target.value || null })}
        >
          <option value="">Todos os tipos</option>
          {TIPOS.map((t) => (
            <option key={t.value} value={t.value}>
              {t.label}
            </option>
          ))}
        </Select>
        <Select
          aria-label="Instituição"
          inputSize="sm"
          value={filtros.instituicaoId}
          active={Boolean(filtros.instituicaoId)}
          onChange={(e) => onAlterar({ instituicaoId: e.target.value || null })}
        >
          <option value="">Todas as instituições</option>
          {instituicoes.map((i) => (
            <option key={i.id} value={i.id}>
              {i.nome}
            </option>
          ))}
        </Select>
        <Select
          aria-label="Status"
          inputSize="sm"
          value={filtros.status}
          active={Boolean(filtros.status)}
          onChange={(e) => onAlterar({ status: e.target.value || null })}
        >
          <option value="">Todos os status</option>
          {STATUS_PROPOSTA.map((s) => (
            <option key={s.value} value={s.value}>
              {s.label}
            </option>
          ))}
        </Select>
        <Select
          aria-label="Veículo"
          inputSize="sm"
          value={filtros.veiculoId}
          active={Boolean(filtros.veiculoId)}
          onChange={(e) => onAlterar({ veiculoId: e.target.value || null })}
        >
          <option value="">Todos os veículos</option>
          {veiculos.map((v) => (
            <option key={v.id} value={v.id}>
              {descricaoVeiculo(v)}
            </option>
          ))}
        </Select>
        {ativo && (
          <Button size="sm" variant="ghost" icon="x" onClick={onLimpar}>
            Limpar filtros
          </Button>
        )}
      </div>
    </div>
  );
}
