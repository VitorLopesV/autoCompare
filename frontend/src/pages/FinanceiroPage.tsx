import { useCallback, useMemo, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Button } from '../components/Button';
import { ConfirmModal } from '../components/ConfirmModal';
import { EmptyState } from '../components/Feedback';
import { useDisclosure } from '../components/Modal';
import { QueryState } from '../components/QueryState';
import { PageHeader } from '../layout/PageHeader';
import { notify } from '../lib/toast';
import { useTodosVeiculos } from './Veiculos/api';
import {
  useDuplicarRegistro,
  useExcluirRegistro,
  useInstituicoes,
  useRegistrosFinanceiros,
  type FiltrosRegistros as Filtros,
} from './Financeiro/api';
import { ComparacaoModal } from './Financeiro/Comparacao/ComparacaoModal';
import { ComparacoesSalvasModal } from './Financeiro/Comparacao/ComparacoesSalvasModal';
import { FiltrosRegistros } from './Financeiro/FiltrosRegistros';
import { InstituicoesModal } from './Financeiro/InstituicoesModal';
import { ListaRegistros } from './Financeiro/ListaRegistros';
import { RegistroFormModal } from './Financeiro/RegistroFormModal';
import {
  STATUS_PROPOSTA,
  TIPOS,
  codigoDoRegistro,
  type Registro,
  type TipoRegistro,
} from './Financeiro/types';
import { VinculoModal } from './Financeiro/VinculoModal';

type FormularioAberto = { tipo: TipoRegistro; registro: Registro | null };

/** Painel Financeiro: lista única de simulações e propostas, instituições e vínculo com veículos. */
export function FinanceiroPage() {
  const [params, setParams] = useSearchParams();
  const filtros: Filtros = useMemo(() => {
    const tipo = params.get('tipo');
    const status = params.get('status');
    return {
      tipo: TIPOS.some((t) => t.value === tipo) ? (tipo as TipoRegistro) : '',
      instituicaoId: params.get('instituicao') ?? '',
      status: STATUS_PROPOSTA.some((s) => s.value === status) ? (status as Filtros['status']) : '',
      veiculoId: params.get('veiculo') ?? '',
      page: Math.max(0, Number(params.get('pagina') ?? 0) || 0),
    };
  }, [params]);

  const alterar = useCallback(
    (mudancas: Partial<Record<keyof Filtros | 'pagina', string | null>>) => {
      setParams(
        (atual) => {
          const novo = new URLSearchParams(atual);
          const nomes: Record<string, string> = {
            instituicaoId: 'instituicao',
            veiculoId: 'veiculo',
          };
          for (const [chave, valor] of Object.entries(mudancas)) {
            const nome = nomes[chave] ?? chave;
            if (valor) novo.set(nome, valor);
            else novo.delete(nome);
          }
          if (!('pagina' in mudancas)) novo.delete('pagina');
          return novo;
        },
        { replace: true },
      );
    },
    [setParams],
  );
  const temFiltro = Boolean(
    filtros.tipo || filtros.instituicaoId || filtros.status || filtros.veiculoId,
  );

  const consulta = useRegistrosFinanceiros(filtros);
  const instituicoes = useInstituicoes();
  const veiculos = useTodosVeiculos();
  const duplicar = useDuplicarRegistro();
  const excluir = useExcluirRegistro();

  const instituicoesModal = useDisclosure();
  const salvasModal = useDisclosure();
  const [selecionados, setSelecionados] = useState<ReadonlySet<string>>(new Set());
  const [comparando, setComparando] = useState(false);
  const alternarSelecao = (id: string) =>
    setSelecionados((atual) => {
      const novo = new Set(atual);
      if (!novo.delete(id)) novo.add(id);
      return novo;
    });
  const [formulario, setFormulario] = useState<FormularioAberto | null>(null);
  const [vinculando, setVinculando] = useState<Registro | null>(null);
  const [excluindo, setExcluindo] = useState<Registro | null>(null);

  const semRegistros = consulta.isSuccess && consulta.data.total === 0 && !temFiltro;

  return (
    <div className="page">
      <PageHeader
        title="Financeiro"
        summary="Simulações e propostas de financiamento em uma lista só."
        actions={
          <>
            <Button icon="scale" onClick={salvasModal.open}>
              Comparações salvas
            </Button>
            <Button icon="wallet" onClick={instituicoesModal.open}>
              Instituições
            </Button>
            <Button icon="mail" onClick={() => setFormulario({ tipo: 'PROPOSTA', registro: null })}>
              Registrar proposta
            </Button>
            <Button
              variant="primary"
              icon="calculator"
              onClick={() => setFormulario({ tipo: 'SIMULACAO', registro: null })}
            >
              Nova simulação
            </Button>
          </>
        }
      />

      {!semRegistros && (
        <FiltrosRegistros
          filtros={filtros}
          instituicoes={instituicoes.data ?? []}
          veiculos={veiculos.data?.itens ?? []}
          onAlterar={alterar}
          onLimpar={() =>
            alterar({ tipo: null, instituicaoId: null, status: null, veiculoId: null })
          }
        />
      )}

      <QueryState
        query={consulta}
        errorTitle="Não foi possível carregar os registros"
        isEmpty={(d) => d.total === 0}
        empty={
          temFiltro ? (
            <EmptyState
              icon="search"
              title="Nenhum registro com esses filtros"
              actions={
                <Button
                  icon="x"
                  onClick={() =>
                    alterar({ tipo: null, instituicaoId: null, status: null, veiculoId: null })
                  }
                >
                  Limpar filtros
                </Button>
              }
            >
              Mude ou limpe os filtros para ver os outros registros.
            </EmptyState>
          ) : (
            <EmptyState
              hero
              icon="calculator"
              title="Simule um financiamento"
              actions={
                <>
                  <Button onClick={() => setFormulario({ tipo: 'PROPOSTA', registro: null })}>
                    Registrar proposta
                  </Button>
                  <Button
                    variant="primary"
                    onClick={() => setFormulario({ tipo: 'SIMULACAO', registro: null })}
                  >
                    Nova simulação
                  </Button>
                </>
              }
            >
              Ou registre a proposta que você recebeu do banco. O veículo é opcional.
            </EmptyState>
          )
        }
      >
        {(pagina) => (
          <ListaRegistros
            pagina={pagina}
            selecionados={selecionados}
            onAlternarSelecao={alternarSelecao}
            onIrParaPagina={(p) => alterar({ pagina: p > 0 ? String(p) : null })}
            acoes={{
              onEditar: (r) => setFormulario({ tipo: r.tipo, registro: r }),
              onDuplicar: (r) =>
                duplicar.mutate(r.id, {
                  onSuccess: (nova) =>
                    notify.success('Registro duplicado', `Criado ${codigoDoRegistro(nova.id)}.`),
                }),
              onExcluir: setExcluindo,
              onVincular: setVinculando,
            }}
          />
        )}
      </QueryState>

      {selecionados.size > 0 && (
        <div className="card selbar" role="region" aria-label="Registros selecionados">
          <span>
            {selecionados.size}{' '}
            {selecionados.size === 1 ? 'registro selecionado' : 'registros selecionados'}
          </span>
          <Button className="ml-auto" variant="ghost" onClick={() => setSelecionados(new Set())}>
            Limpar seleção
          </Button>
          <Button
            variant="primary"
            icon="scale"
            disabled={selecionados.size < 2}
            title={selecionados.size < 2 ? 'Selecione ao menos 2 registros' : undefined}
            onClick={() => setComparando(true)}
          >
            Comparar
          </Button>
        </div>
      )}

      {comparando && (
        <ComparacaoModal registroIds={[...selecionados]} onClose={() => setComparando(false)} />
      )}
      <ComparacoesSalvasModal open={salvasModal.isOpen} onClose={salvasModal.close} />
      {formulario && (
        <RegistroFormModal
          key={formulario.registro?.id ?? formulario.tipo}
          open
          tipo={formulario.tipo}
          registro={formulario.registro}
          onClose={() => setFormulario(null)}
        />
      )}
      <InstituicoesModal open={instituicoesModal.isOpen} onClose={instituicoesModal.close} />
      {vinculando && (
        <VinculoModal
          key={vinculando.id}
          registro={vinculando}
          onClose={() => setVinculando(null)}
        />
      )}
      <ConfirmModal
        open={excluindo !== null}
        onClose={() => setExcluindo(null)}
        title={excluindo ? `Excluir ${codigoDoRegistro(excluindo.id)}?` : 'Excluir registro?'}
        loading={excluir.isPending}
        onConfirm={() => {
          if (!excluindo) return;
          excluir.mutate(excluindo.id, {
            onSuccess: () => {
              setSelecionados((atual) => {
                const novo = new Set(atual);
                novo.delete(excluindo.id);
                return novo;
              });
              setExcluindo(null);
              notify.success('Registro excluído');
            },
          });
        }}
      >
        {excluindo?.tipo === 'PROPOSTA' ? 'A proposta' : 'A simulação'} será apagada. Esta ação não
        pode ser desfeita.
      </ConfirmModal>
    </div>
  );
}
