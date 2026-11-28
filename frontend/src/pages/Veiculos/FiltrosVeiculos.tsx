import { VEHICLE_STATES, type VehicleState } from '../../components/Badge';
import { Button } from '../../components/Button';
import { Chip, Segmented } from '../../components/Controls';
import { Select, TextInput } from '../../components/Field';
import type { FiltrosVeiculos as Filtros } from './api';
import { ORDENS, type Modo } from './useListaParams';

type Props = {
  filtros: Filtros;
  modo: Modo;
  temFiltro: boolean;
  onAlterar: (mudancas: Partial<Record<string, string | string[] | null>>) => void;
  onLimpar: () => void;
};

/** Filtros combináveis (estado, marca, modelo, ano, preço), ordenação e alternância cards/tabela. */
export function FiltrosVeiculos({ filtros, modo, temFiltro, onAlterar, onLimpar }: Props) {
  const alternarEstado = (estado: VehicleState) => {
    const atual = filtros.estado;
    onAlterar({
      estado: atual.includes(estado) ? atual.filter((e) => e !== estado) : [...atual, estado],
    });
  };
  return (
    <div className="filters card filters-veiculos" role="search" aria-label="Filtros de veículos">
      <div className="filtros-linha">
        <div className="filtros-estados" role="group" aria-label="Estado">
          {(Object.keys(VEHICLE_STATES) as VehicleState[]).map((e) => (
            <Chip
              key={e}
              pressed={filtros.estado.includes(e)}
              dotColor={VEHICLE_STATES[e].color}
              onClick={() => alternarEstado(e)}
            >
              {VEHICLE_STATES[e].label}
            </Chip>
          ))}
        </div>
        <div className="filtros-vista">
          <Select
            aria-label="Ordenar por"
            inputSize="sm"
            value={filtros.sort}
            onChange={(e) => onAlterar({ ordem: e.target.value || null })}
          >
            {ORDENS.map((o) => (
              <option key={o.value} value={o.value}>
                {o.label}
              </option>
            ))}
          </Select>
          <Segmented
            label="Modo de exibição"
            value={modo}
            onChange={(m) => onAlterar({ modo: m === 'tabela' ? 'tabela' : null })}
            options={[
              { value: 'cards', label: 'Cards', icon: 'grid' },
              { value: 'tabela', label: 'Tabela', icon: 'table' },
            ]}
          />
        </div>
      </div>
      <div className="filtros-linha">
        <TextInput
          aria-label="Marca"
          placeholder="Marca"
          prefixIcon="search"
          inputSize="sm"
          value={filtros.marca}
          active={Boolean(filtros.marca)}
          onChange={(e) => onAlterar({ marca: e.target.value || null })}
        />
        <TextInput
          aria-label="Modelo"
          placeholder="Modelo"
          inputSize="sm"
          value={filtros.modelo}
          active={Boolean(filtros.modelo)}
          onChange={(e) => onAlterar({ modelo: e.target.value || null })}
        />
        <TextInput
          aria-label="Ano a partir de"
          placeholder="Ano de"
          inputMode="numeric"
          inputSize="sm"
          value={filtros.anoMin}
          active={Boolean(filtros.anoMin)}
          onChange={(e) => onAlterar({ anoMin: e.target.value || null })}
        />
        <TextInput
          aria-label="Ano até"
          placeholder="Ano até"
          inputMode="numeric"
          inputSize="sm"
          value={filtros.anoMax}
          active={Boolean(filtros.anoMax)}
          onChange={(e) => onAlterar({ anoMax: e.target.value || null })}
        />
        <TextInput
          aria-label="Preço a partir de"
          placeholder="Preço de"
          inputMode="decimal"
          prefix="R$"
          inputSize="sm"
          value={filtros.precoMin}
          active={Boolean(filtros.precoMin)}
          onChange={(e) => onAlterar({ precoMin: e.target.value || null })}
        />
        <TextInput
          aria-label="Preço até"
          placeholder="Preço até"
          inputMode="decimal"
          prefix="R$"
          inputSize="sm"
          value={filtros.precoMax}
          active={Boolean(filtros.precoMax)}
          onChange={(e) => onAlterar({ precoMax: e.target.value || null })}
        />
        {temFiltro && (
          <Button size="sm" variant="ghost" icon="x" onClick={onLimpar}>
            Limpar filtros
          </Button>
        )}
      </div>
    </div>
  );
}
