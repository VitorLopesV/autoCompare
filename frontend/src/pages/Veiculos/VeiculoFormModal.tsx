import { useState } from 'react';
import { Modal } from '../../components/Modal';
import { ApiError, errorMessage } from '../../lib/api';
import { notify } from '../../lib/toast';
import { fieldErrors } from '../../lib/paging';
import { useSalvarVeiculo } from './api';
import { VeiculoForm, valoresDoVeiculo, FORM_VAZIO, type ValoresForm } from './VeiculoForm';
import type { Veiculo, VeiculoEntrada } from './types';

export type Rascunho = {
  valores: ValoresForm;
  camposAutomaticos: string[];
  fotos: { token: string; nomeOriginal: string }[];
  aviso?: string;
};

/** Cadastro manual, edição ou revisão do rascunho de uma importação, tudo no mesmo formulário. */
export function VeiculoFormModal({
  open,
  onClose,
  veiculo,
  rascunho,
  onSalvo,
}: {
  open: boolean;
  onClose: () => void;
  /** Quando vem, é edição. */
  veiculo?: Veiculo | null;
  rascunho?: Rascunho;
  onSalvo?: (veiculo: Veiculo) => void;
}) {
  const salvar = useSalvarVeiculo();
  const [errosServidor, setErrosServidor] = useState<Record<string, string>>({});
  const edicao = Boolean(veiculo);

  const aoSalvar = (entrada: VeiculoEntrada) => {
    setErrosServidor({});
    salvar.mutate(
      { id: veiculo?.id, entrada },
      {
        onSuccess: (salvo) => {
          notify.success(edicao ? 'Veículo atualizado' : 'Veículo cadastrado');
          onSalvo?.(salvo);
          onClose();
        },
        onError: (erro) => {
          const campos = erro instanceof ApiError ? fieldErrors(erro.details) : {};
          if (Object.keys(campos).length > 0) setErrosServidor(campos);
          else notify.error('Não foi possível salvar', errorMessage(erro));
        },
      },
    );
  };

  const inicial = veiculo ? valoresDoVeiculo(veiculo) : (rascunho?.valores ?? FORM_VAZIO);

  return (
    <Modal
      open={open}
      onClose={onClose}
      size="lg"
      icon={edicao ? 'edit' : 'plus'}
      title={edicao ? 'Editar veículo' : rascunho ? 'Revisar dados importados' : 'Novo veículo'}
      description={
        rascunho
          ? 'Confira os dados lidos do anúncio antes de salvar.'
          : 'Os campos com * são obrigatórios.'
      }
      dismissible={!salvar.isPending}
    >
      <VeiculoForm
        idForm="form-veiculo"
        inicial={inicial}
        camposAutomaticos={veiculo ? veiculo.camposAutomaticos : rascunho?.camposAutomaticos}
        fotosImportadas={rascunho?.fotos}
        aviso={rascunho?.aviso}
        errosServidor={errosServidor}
        salvando={salvar.isPending}
        rotuloSalvar={edicao ? 'Salvar alterações' : 'Cadastrar veículo'}
        onSalvar={aoSalvar}
        onCancelar={onClose}
      />
    </Modal>
  );
}
