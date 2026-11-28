import { useState, type FormEvent } from 'react';
import { Button } from '../../../components/Button';
import { Alert, ErrorState, ListSkeleton } from '../../../components/Feedback';
import { Field, TextInput } from '../../../components/Field';
import { Modal } from '../../../components/Modal';
import { ApiError, errorMessage } from '../../../lib/api';
import { fieldErrors } from '../../../lib/paging';
import { notify } from '../../../lib/toast';
import { useCompararRegistros, useSalvarComparacao } from './api';
import { TabelaComparacao } from './TabelaComparacao';

/** Compara os registros selecionados e permite salvar a comparação com um nome. */
export function ComparacaoModal({
  registroIds,
  onClose,
}: {
  registroIds: string[];
  onClose: () => void;
}) {
  const consulta = useCompararRegistros(registroIds);
  const salvar = useSalvarComparacao();
  const [nome, setNome] = useState('');
  const [erro, setErro] = useState<string>();
  const [salva, setSalva] = useState(false);

  const enviar = (e: FormEvent) => {
    e.preventDefault();
    if (nome.trim() === '') {
      setErro('Dê um nome para a comparação.');
      return;
    }
    setErro(undefined);
    salvar.mutate(
      { nome: nome.trim(), registroIds },
      {
        onSuccess: () => {
          setSalva(true);
          notify.success('Comparação salva', 'Você pode abri-la em "Comparações salvas".');
        },
        onError: (e2) => {
          const campos = e2 instanceof ApiError ? fieldErrors(e2.details) : {};
          if (campos.nome) setErro(campos.nome);
          else notify.error('Não foi possível salvar', errorMessage(e2));
        },
      },
    );
  };

  return (
    <Modal
      open
      onClose={onClose}
      size="xl"
      icon="scale"
      title="Comparação financeira"
      description={`${registroIds.length} registros lado a lado. Os destaques mostram o menor valor de cada indicador; não há vencedor geral.`}
    >
      {consulta.isPending ? (
        <ListSkeleton rows={4} />
      ) : consulta.isError ? (
        <ErrorState
          title="Não foi possível comparar os registros"
          message={errorMessage(consulta.error)}
          onRetry={() => void consulta.refetch()}
          retrying={consulta.isFetching}
        />
      ) : (
        <div className="detalhes">
          <TabelaComparacao resultado={consulta.data} />
          <p className="muted t-cap">
            <span className="fx" aria-hidden="true">
              ƒx
            </span>{' '}
            calculado pelo sistema · sem selo: informado por você · “Não informado”: sem dado para
            comparar.
          </p>
          {salva ? (
            <Alert tone="ok">Comparação salva com os valores de agora.</Alert>
          ) : (
            <form
              onSubmit={enviar}
              noValidate
              className="form-actions"
              aria-label="Salvar comparação"
            >
              <Field label="Nome da comparação" error={erro}>
                <TextInput
                  value={nome}
                  onChange={(e) => setNome(e.target.value)}
                  maxLength={160}
                  placeholder="Ex.: Civic, banco x cooperativa"
                />
              </Field>
              <Button type="submit" icon="check" loading={salvar.isPending}>
                Salvar comparação
              </Button>
            </form>
          )}
        </div>
      )}
    </Modal>
  );
}
