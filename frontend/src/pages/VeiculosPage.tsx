import { useState } from 'react';
import { Button } from '../components/Button';
import { EmptyState } from '../components/Feedback';
import { Icon } from '../components/Icon';
import { Modal, useDisclosure } from '../components/Modal';
import { QueryState } from '../components/QueryState';
import { PageHeader } from '../layout/PageHeader';
import { useVeiculos } from './Veiculos/api';
import { FiltrosVeiculos } from './Veiculos/FiltrosVeiculos';
import { HistoricoGeral } from './Veiculos/Historico/HistoricoGeral';
import { ImportarModal } from './Veiculos/ImportarModal';
import { ListaVeiculos } from './Veiculos/ListaVeiculos';
import { useListaParams } from './Veiculos/useListaParams';
import { VeiculoDetalhes } from './Veiculos/VeiculoDetalhes';
import { VeiculoFormModal } from './Veiculos/VeiculoFormModal';
import type { Veiculo } from './Veiculos/types';

/**
 * Painel Veículos: listagem com filtros, cadastro manual e por link, detalhes (FIPE, fotos e
 * histórico) e, à direita, o histórico geral de alterações.
 */
export function VeiculosPage() {
  const lista = useListaParams();
  const consulta = useVeiculos(lista.filtros);
  const cadastro = useDisclosure();
  const importacao = useDisclosure();
  const historico = useDisclosure();
  const [editando, setEditando] = useState<Veiculo | null>(null);

  const veiculos = consulta.data?.itens ?? [];

  const acoes = (
    <>
      <Button className="hist-open" icon="history" onClick={historico.open}>
        Histórico
      </Button>
      <Button icon="link" onClick={importacao.open}>
        Importar por link
      </Button>
      <Button variant="primary" icon="plus" onClick={cadastro.open}>
        Novo veículo
      </Button>
    </>
  );

  const semCadastro = consulta.isSuccess && consulta.data.total === 0 && !lista.temFiltro;

  return (
    <div className="page vp-page">
      <PageHeader
        title="Veículos"
        summary="Os carros que você está considerando."
        actions={acoes}
      />
      <div className="vp-layout">
        <div className="vc-main vp-main">
          {!semCadastro && (
            <FiltrosVeiculos
              filtros={lista.filtros}
              modo={lista.modo}
              temFiltro={lista.temFiltro}
              onAlterar={lista.alterar}
              onLimpar={lista.limpar}
            />
          )}
          <QueryState
            query={consulta}
            errorTitle="Não foi possível carregar os veículos"
            isEmpty={(d) => d.total === 0}
            empty={
              lista.temFiltro ? (
                <EmptyState
                  icon="search"
                  title="Nenhum veículo com esses filtros"
                  actions={
                    <Button onClick={lista.limpar} icon="x">
                      Limpar filtros
                    </Button>
                  }
                >
                  Mude ou limpe os filtros para ver os outros veículos.
                </EmptyState>
              ) : (
                <EmptyState
                  hero
                  icon="car"
                  title="Nenhum veículo por aqui ainda"
                  actions={
                    <>
                      <Button onClick={cadastro.open}>Cadastro manual</Button>
                      <Button variant="primary" icon="link" onClick={importacao.open}>
                        Importar por link
                      </Button>
                    </>
                  }
                >
                  Cadastre o primeiro carro que você está considerando. Cole o link do anúncio ou
                  preencha à mão: os campos são os mesmos.
                </EmptyState>
              )
            }
          >
            {(pagina) => (
              <ListaVeiculos
                pagina={pagina}
                modo={lista.modo}
                ordem={lista.filtros.sort}
                onOrdenar={(valor) => lista.alterar({ ordem: valor || null })}
                onAbrir={lista.abrirDetalhes}
                onEditar={setEditando}
                onIrParaPagina={lista.irParaPagina}
              />
            )}
          </QueryState>
        </div>

        <aside className="hist-col" aria-label="Histórico geral">
          <HistoricoGeral veiculos={veiculos} onAbrirVeiculo={lista.abrirDetalhes} />
        </aside>
        <aside className="hist-rail is-alt" aria-label="Histórico recolhido">
          <Button iconOnly variant="ghost" aria-label="Abrir histórico" onClick={historico.open}>
            <Icon name="history" />
          </Button>
        </aside>
      </div>

      <VeiculoFormModal
        open={cadastro.isOpen}
        onClose={cadastro.close}
        onSalvo={(v) => lista.abrirDetalhes(v.id)}
      />
      <ImportarModal
        open={importacao.isOpen}
        onClose={importacao.close}
        onSalvo={(v) => lista.abrirDetalhes(v.id)}
      />
      <VeiculoFormModal
        open={editando !== null}
        onClose={() => setEditando(null)}
        veiculo={editando}
      />
      <VeiculoDetalhes
        veiculoId={lista.detalhes}
        onClose={() => lista.abrirDetalhes(null)}
        onEditar={(v) => {
          lista.abrirDetalhes(null);
          setEditando(v);
        }}
      />
      <Modal
        open={historico.isOpen}
        onClose={historico.close}
        size="lg"
        icon="history"
        title="Histórico de alterações"
        description="Tudo o que mudou nos seus veículos, feito por você ou pelo sistema."
      >
        <HistoricoGeral
          veiculos={veiculos}
          onAbrirVeiculo={(id) => {
            historico.close();
            lista.abrirDetalhes(id);
          }}
        />
      </Modal>
    </div>
  );
}
