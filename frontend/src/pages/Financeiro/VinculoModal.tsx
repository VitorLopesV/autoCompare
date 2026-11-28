import { useState } from 'react';
import { Button } from '../../components/Button';
import { Field, Select } from '../../components/Field';
import { Modal } from '../../components/Modal';
import { notify } from '../../lib/toast';
import { useTodosVeiculos } from '../Veiculos/api';
import { descricaoVeiculo } from '../Veiculos/labels';
import { useVincularVeiculo } from './api';
import { codigoDoRegistro, type Registro } from './types';

/** Associar, trocar ou remover o veículo de um registro financeiro. */
export function VinculoModal({
  registro,
  onClose,
}: {
  registro: Registro | null;
  onClose: () => void;
}) {
  const veiculos = useTodosVeiculos();
  const vincular = useVincularVeiculo();
  const [escolhido, setEscolhido] = useState(registro?.veiculo?.id ?? '');

  const salvar = (veiculoId: string | null) => {
    if (!registro) return;
    vincular.mutate(
      { id: registro.id, veiculoId },
      {
        onSuccess: () => {
          notify.success(veiculoId ? 'Veículo associado' : 'Vínculo removido');
          onClose();
        },
      },
    );
  };

  return (
    <Modal
      open={registro !== null}
      onClose={onClose}
      size="sm"
      icon="car"
      title="Veículo relacionado"
      description={registro ? `Registro ${codigoDoRegistro(registro.id)}` : undefined}
      dismissible={!vincular.isPending}
      footer={
        <>
          {registro?.veiculo && (
            <Button
              variant="danger-soft"
              onClick={() => salvar(null)}
              disabled={vincular.isPending}
            >
              Remover vínculo
            </Button>
          )}
          <Button
            variant="ghost"
            className="ml-auto"
            onClick={onClose}
            disabled={vincular.isPending}
          >
            Cancelar
          </Button>
          <Button
            variant="primary"
            loading={vincular.isPending}
            disabled={escolhido === '' || escolhido === registro?.veiculo?.id}
            onClick={() => salvar(escolhido)}
          >
            {registro?.veiculo ? 'Trocar veículo' : 'Associar veículo'}
          </Button>
        </>
      }
    >
      <Field label="Veículo">
        <Select value={escolhido} onChange={(e) => setEscolhido(e.target.value)}>
          <option value="">Selecione…</option>
          {veiculos.data?.itens.map((v) => (
            <option key={v.id} value={v.id}>
              {descricaoVeiculo(v)}
            </option>
          ))}
        </Select>
      </Field>
    </Modal>
  );
}
