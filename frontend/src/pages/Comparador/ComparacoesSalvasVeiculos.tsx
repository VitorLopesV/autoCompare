import { useState } from 'react';
import { Badge } from '../../components/Badge';
import { Button } from '../../components/Button';
import { ConfirmModal } from '../../components/ConfirmModal';
import { EmptyState, ErrorState, ListSkeleton } from '../../components/Feedback';
import { Modal } from '../../components/Modal';
import { QueryState } from '../../components/QueryState';
import { errorMessage } from '../../lib/api';
import { formatDateTime } from '../../lib/format';
import { notify } from '../../lib/toast';
import {
  useComparacaoVeiculos,
  useComparacoesVeiculos,
  useExcluirComparacaoVeiculos,
  type ComparacaoVeiculosResumo,
  type ResultadoDestaques,
  type ResultadoPontuacao,
} from './api';
import { ViewDestaques } from './ViewDestaques';
import { ViewPontuacao } from './ViewPontuacao';

const TIPOS = { DESTAQUES: 'Destaques', PONTUACAO: 'Pontuação' } as const;

function Aberta({ id, onVoltar }: { id: string; onVoltar: () => void }) {
  const consulta = useComparacaoVeiculos(id);
  if (consulta.isPending) return <ListSkeleton rows={4} />;
  if (consulta.isError) {
    return (
      <ErrorState
        title="Não foi possível abrir a comparação"
        message={errorMessage(consulta.error)}
        onRetry={() => void consulta.refetch()}
        retrying={consulta.isFetching}
      />
    );
  }
  const c = consulta.data;
  return (
    <div className="detalhes">
      <div className="form-actions">
        <Button size="sm" variant="ghost" onClick={onVoltar}>
          ← Voltar à lista
        </Button>
        <div>
          <strong>{c.nome}</strong>
          <p className="muted t-cap">
            Valores do momento em que foi salva, em {formatDateTime(c.criadoEm)}. Mudanças ou
            exclusões de veículos depois disso não alteram esta comparação.
          </p>
        </div>
      </div>
      {c.tipo === 'DESTAQUES' ? (
        <ViewDestaques resultado={c.resultado as ResultadoDestaques} />
      ) : (
        <ViewPontuacao resultado={c.resultado as ResultadoPontuacao} />
      )}
    </div>
  );
}

/** Lista, abre e exclui comparações de veículos salvas. Excluir não apaga os veículos. */
export function ComparacoesSalvasVeiculos({
  open,
  onClose,
}: {
  open: boolean;
  onClose: () => void;
}) {
  const consulta = useComparacoesVeiculos(open);
  const excluir = useExcluirComparacaoVeiculos();
  const [aberta, setAberta] = useState<string | null>(null);
  const [aExcluir, setAExcluir] = useState<ComparacaoVeiculosResumo | null>(null);

  const fechar = () => {
    setAberta(null);
    setAExcluir(null);
    onClose();
  };

  return (
    <>
      <Modal
        open={open}
        onClose={fechar}
        size="xl"
        icon="scale"
        title="Comparações salvas"
        description="Comparações de veículos que você guardou."
      >
        {aberta ? (
          <Aberta id={aberta} onVoltar={() => setAberta(null)} />
        ) : (
          <QueryState
            query={consulta}
            errorTitle="Não foi possível carregar as comparações"
            empty={
              <EmptyState icon="scale" title="Nenhuma comparação salva">
                Compare dois ou mais veículos e salve o resultado para consultar depois.
              </EmptyState>
            }
          >
            {(lista) => (
              <ul className="lista-simples">
                {lista.map((c) => (
                  <li key={c.id} className="lista-simples-item">
                    <div>
                      <strong>{c.nome}</strong> <Badge tone="indigo">{TIPOS[c.tipo]}</Badge>
                      <div className="muted t-cap">
                        {formatDateTime(c.criadoEm)} · {c.quantidadeVeiculos} veículos
                      </div>
                    </div>
                    <div className="row-actions">
                      <Button
                        size="sm"
                        onClick={() => setAberta(c.id)}
                        aria-label={`Abrir ${c.nome}`}
                      >
                        Abrir
                      </Button>
                      <Button
                        size="sm"
                        variant="ghost"
                        onClick={() => setAExcluir(c)}
                        aria-label={`Excluir ${c.nome}`}
                      >
                        Excluir
                      </Button>
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </QueryState>
        )}
      </Modal>
      <ConfirmModal
        open={aExcluir !== null}
        onClose={() => setAExcluir(null)}
        title="Excluir comparação?"
        loading={excluir.isPending}
        onConfirm={() => {
          if (!aExcluir) return;
          excluir.mutate(aExcluir.id, {
            onSuccess: () => {
              notify.success('Comparação excluída', 'Os veículos não foram alterados.');
              setAExcluir(null);
            },
            onError: (e) => notify.error('Não foi possível excluir', errorMessage(e)),
          });
        }}
      >
        “{aExcluir?.nome}” será excluída. Os veículos comparados continuam cadastrados.
      </ConfirmModal>
    </>
  );
}
