import { useState, type FormEvent } from 'react';
import { Button } from '../../components/Button';
import { EmptyState } from '../../components/Feedback';
import { Field, TextArea, TextInput } from '../../components/Field';
import { Modal } from '../../components/Modal';
import { QueryState } from '../../components/QueryState';
import { NotInformed } from '../../components/Values';
import { ApiError, errorMessage } from '../../lib/api';
import { fieldErrors } from '../../lib/paging';
import { notify } from '../../lib/toast';
import { useInstituicoes, useSalvarInstituicao } from './api';
import type { Instituicao } from './types';

function FormularioInstituicao({
  instituicao,
  onFechar,
}: {
  instituicao: Instituicao | null;
  onFechar: () => void;
}) {
  const salvar = useSalvarInstituicao();
  const [nome, setNome] = useState(instituicao?.nome ?? '');
  const [tipo, setTipo] = useState(instituicao?.tipo ?? '');
  const [observacoes, setObservacoes] = useState(instituicao?.observacoes ?? '');
  const [erros, setErros] = useState<Record<string, string>>({});

  const enviar = (e: FormEvent) => {
    e.preventDefault();
    if (nome.trim() === '') {
      setErros({ nome: 'Informe o nome da instituição.' });
      return;
    }
    setErros({});
    salvar.mutate(
      {
        id: instituicao?.id,
        entrada: {
          nome: nome.trim(),
          tipo: tipo.trim() === '' ? null : tipo.trim(),
          observacoes: observacoes.trim() === '' ? null : observacoes.trim(),
        },
      },
      {
        onSuccess: () => {
          notify.success(instituicao ? 'Instituição atualizada' : 'Instituição cadastrada');
          onFechar();
        },
        onError: (erro) => {
          const campos = erro instanceof ApiError ? fieldErrors(erro.details) : {};
          if (Object.keys(campos).length > 0) setErros(campos);
          else notify.error('Não foi possível salvar', errorMessage(erro));
        },
      },
    );
  };

  return (
    <form onSubmit={enviar} noValidate className="veiculo-form" aria-label="Instituição financeira">
      <div className="form-grid">
        <Field label="Nome" required error={erros.nome}>
          <TextInput
            value={nome}
            onChange={(e) => setNome(e.target.value)}
            maxLength={160}
            data-autofocus
          />
        </Field>
        <Field label="Tipo" error={erros.tipo} hint="Banco, cooperativa, financeira…">
          <TextInput value={tipo} onChange={(e) => setTipo(e.target.value)} maxLength={80} />
        </Field>
      </div>
      <Field label="Observações" error={erros.observacoes}>
        <TextArea value={observacoes} onChange={(e) => setObservacoes(e.target.value)} rows={3} />
      </Field>
      <div className="form-actions">
        <Button variant="ghost" className="ml-auto" onClick={onFechar} disabled={salvar.isPending}>
          Cancelar
        </Button>
        <Button type="submit" variant="primary" icon="check" loading={salvar.isPending}>
          {instituicao ? 'Salvar alterações' : 'Cadastrar instituição'}
        </Button>
      </div>
    </form>
  );
}

/** Cadastrar, consultar e editar instituições financeiras. */
export function InstituicoesModal({ open, onClose }: { open: boolean; onClose: () => void }) {
  const consulta = useInstituicoes();
  const [formulario, setFormulario] = useState<{ instituicao: Instituicao | null } | null>(null);

  const fechar = () => {
    setFormulario(null);
    onClose();
  };

  return (
    <Modal
      open={open}
      onClose={fechar}
      size="md"
      icon="wallet"
      title="Instituições financeiras"
      description="Bancos e financeiras das suas propostas."
      footer={
        formulario ? undefined : (
          <>
            <Button variant="ghost" onClick={fechar}>
              Fechar
            </Button>
            <Button
              className="ml-auto"
              variant="primary"
              icon="plus"
              onClick={() => setFormulario({ instituicao: null })}
            >
              Nova instituição
            </Button>
          </>
        )
      }
    >
      {formulario ? (
        <FormularioInstituicao
          key={formulario.instituicao?.id ?? 'nova'}
          instituicao={formulario.instituicao}
          onFechar={() => setFormulario(null)}
        />
      ) : (
        <QueryState
          query={consulta}
          errorTitle="Não foi possível carregar as instituições"
          empty={
            <EmptyState icon="wallet" title="Nenhuma instituição cadastrada">
              Cadastre o banco ou a financeira de uma proposta para relacioná-la aos seus registros.
            </EmptyState>
          }
        >
          {(instituicoes) => (
            <ul className="lista-simples">
              {instituicoes.map((i) => (
                <li key={i.id} className="lista-simples-item">
                  <div>
                    <strong>{i.nome}</strong>
                    <div className="muted t-cap">
                      {i.tipo ?? <NotInformed icon={false}>Tipo não informado</NotInformed>}
                    </div>
                    {i.observacoes && <div className="t-cap">{i.observacoes}</div>}
                  </div>
                  <Button
                    size="sm"
                    variant="ghost"
                    icon="edit"
                    aria-label={`Editar ${i.nome}`}
                    onClick={() => setFormulario({ instituicao: i })}
                  >
                    Editar
                  </Button>
                </li>
              ))}
            </ul>
          )}
        </QueryState>
      )}
    </Modal>
  );
}
