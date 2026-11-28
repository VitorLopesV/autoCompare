import { useState } from 'react';
import { Button } from '../../../components/Button';
import { EmptyState, ErrorState, ListSkeleton } from '../../../components/Feedback';
import { Modal } from '../../../components/Modal';
import { QueryState } from '../../../components/QueryState';
import { errorMessage } from '../../../lib/api';
import { formatDateTime } from '../../../lib/format';
import { useComparacaoFinanceira, useComparacoesFinanceiras } from './api';
import { TabelaComparacao } from './TabelaComparacao';

function ComparacaoAberta({ id, onVoltar }: { id: string; onVoltar: () => void }) {
  const consulta = useComparacaoFinanceira(id);
  return consulta.isPending ? (
    <ListSkeleton rows={4} />
  ) : consulta.isError ? (
    <ErrorState
      title="Não foi possível abrir a comparação"
      message={errorMessage(consulta.error)}
      onRetry={() => void consulta.refetch()}
      retrying={consulta.isFetching}
    />
  ) : (
    <div className="detalhes">
      <div className="form-actions">
        <Button size="sm" variant="ghost" onClick={onVoltar}>
          ← Voltar à lista
        </Button>
        <div>
          <strong>{consulta.data.nome}</strong>
          <p className="muted t-cap">
            Valores do momento em que foi salva, em {formatDateTime(consulta.data.criadoEm)}.
            Mudanças nos registros depois disso não alteram esta comparação.
          </p>
        </div>
      </div>
      <TabelaComparacao resultado={consulta.data} />
    </div>
  );
}

/** Lista e abre as comparações financeiras salvas. */
export function ComparacoesSalvasModal({ open, onClose }: { open: boolean; onClose: () => void }) {
  const consulta = useComparacoesFinanceiras(open);
  const [aberta, setAberta] = useState<string | null>(null);
  const fechar = () => {
    setAberta(null);
    onClose();
  };
  return (
    <Modal
      open={open}
      onClose={fechar}
      size="xl"
      icon="scale"
      title="Comparações salvas"
      description="Comparações financeiras que você guardou."
    >
      {aberta ? (
        <ComparacaoAberta id={aberta} onVoltar={() => setAberta(null)} />
      ) : (
        <QueryState
          query={consulta}
          errorTitle="Não foi possível carregar as comparações"
          empty={
            <EmptyState icon="scale" title="Nenhuma comparação salva">
              Selecione dois ou mais registros na lista, compare e salve para consultar depois.
            </EmptyState>
          }
        >
          {(lista) => (
            <ul className="lista-simples">
              {lista.map((c) => (
                <li key={c.id} className="lista-simples-item">
                  <div>
                    <strong>{c.nome}</strong>
                    <div className="muted t-cap">
                      {formatDateTime(c.criadoEm)} · {c.quantidadeRegistros} registros
                    </div>
                  </div>
                  <Button size="sm" onClick={() => setAberta(c.id)} aria-label={`Abrir ${c.nome}`}>
                    Abrir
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
