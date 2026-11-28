import { useState, type ReactNode } from 'react';
import { Badge, FipeBadge, VehicleStateBadge } from '../../components/Badge';
import { Button } from '../../components/Button';
import { Segmented } from '../../components/Controls';
import { ConfirmModal } from '../../components/ConfirmModal';
import { ErrorState, ListSkeleton } from '../../components/Feedback';
import { Modal } from '../../components/Modal';
import { CalculatedValue, NotInformed, Value } from '../../components/Values';
import { errorMessage } from '../../lib/api';
import {
  formatCurrency,
  formatDateTime,
  formatKm,
  formatMonthRef,
  formatPercent,
} from '../../lib/format';
import { notify } from '../../lib/toast';
import { useExcluirVeiculo, useVeiculo } from './api';
import { Fotos } from './Fotos';
import { EventoItem } from './Historico/EventoItem';
import { useHistoricoVeiculo } from './Historico/api';
import {
  ACIDENTES,
  CAMBIOS,
  COMBUSTIVEIS,
  CONSERVACOES,
  DOCUMENTACOES,
  MANUTENCOES,
  descricaoVeiculo,
  rotulo,
} from './labels';
import type { OrigemAlteracao, Veiculo } from './types';

function Dado({ nome, children, auto }: { nome: string; children: ReactNode; auto?: boolean }) {
  return (
    <div className="dado">
      <dt className="muted t-cap">
        {nome}
        {auto && <span className="src src-auto"> · do anúncio</span>}
      </dt>
      <dd>{children}</dd>
    </div>
  );
}

const texto = (v: string | null | undefined) => <Value value={v} />;

function SecaoFipe({ v }: { v: Veiculo }) {
  const f = v.fipe;
  const indisponivel = f.classificacao === 'INDISPONIVEL' || f.valor === null;
  const rotuloClassificacao =
    f.classificacao === 'ABAIXO'
      ? 'Abaixo da FIPE'
      : f.classificacao === 'ACIMA'
        ? 'Acima da FIPE'
        : f.classificacao === 'IGUAL'
          ? 'Igual à FIPE'
          : null;
  return (
    <section className="sec" aria-label="Referência FIPE">
      <h3 className="sec-title">Referência FIPE</h3>
      {indisponivel ? (
        <div className="fipe-indisponivel">
          <Badge tone="dashed">FIPE indisponível</Badge>
          <p className="muted t-cap">
            Não encontramos uma correspondência confiável na tabela FIPE. O sistema não estima
            valores.
          </p>
        </div>
      ) : (
        <>
          <FipeBadge diffPercent={f.diferencaPercentual} label={rotuloClassificacao ?? undefined} />
          <dl className="dados">
            <Dado nome="Valor anunciado">
              <Value value={v.valorAnunciado} format={formatCurrency} />
            </Dado>
            <Dado nome="Valor desejado">
              <Value value={v.valorDesejado} format={formatCurrency} />
            </Dado>
            <Dado nome="Valor FIPE">
              <Value value={f.valor} format={formatCurrency} />
            </Dado>
            <Dado nome="Diferença em R$">
              <CalculatedValue value={f.diferencaValor} format={formatCurrency} />
            </Dado>
            <Dado nome="Diferença em %">
              <CalculatedValue
                value={f.diferencaPercentual}
                format={(n) => formatPercent(n, 2, { sign: true })}
              />
            </Dado>
            <Dado nome="Classificação">{rotuloClassificacao ?? <NotInformed />}</Dado>
            <Dado nome="Mês de referência">
              <Value value={f.mesReferencia} format={formatMonthRef} />
            </Dado>
          </dl>
        </>
      )}
    </section>
  );
}

function HistoricoDoVeiculo({ veiculoId }: { veiculoId: string }) {
  const [origem, setOrigem] = useState<OrigemAlteracao | ''>('');
  const consulta = useHistoricoVeiculo(veiculoId, origem);
  return (
    <section className="sec" aria-label="Histórico do veículo">
      <h3 className="sec-title">Histórico</h3>
      <Segmented
        label="Origem da alteração"
        value={origem || 'TODAS'}
        onChange={(v) => setOrigem(v === 'TODAS' ? '' : v)}
        options={[
          { value: 'TODAS', label: 'Todas' },
          { value: 'MANUAL', label: 'Manual' },
          { value: 'BOT', label: 'Bot' },
        ]}
      />
      {consulta.isPending ? (
        <ListSkeleton rows={2} />
      ) : consulta.isError ? (
        <ErrorState
          title="Não foi possível carregar o histórico"
          message={errorMessage(consulta.error)}
          onRetry={() => void consulta.refetch()}
          retrying={consulta.isFetching}
        />
      ) : consulta.data.itens.length === 0 ? (
        <p className="muted">Nenhuma alteração registrada para este veículo.</p>
      ) : (
        <ol className="tl">
          {consulta.data.itens.map((e) => (
            <EventoItem key={e.id} evento={e} mostrarVeiculo={false} />
          ))}
        </ol>
      )}
    </section>
  );
}

/** Todos os dados do veículo, a referência FIPE, as fotos e o histórico individual. */
export function VeiculoDetalhes({
  veiculoId,
  onClose,
  onEditar,
}: {
  veiculoId: string | null;
  onClose: () => void;
  onEditar: (veiculo: Veiculo) => void;
}) {
  const consulta = useVeiculo(veiculoId);
  const excluir = useExcluirVeiculo();
  const [confirmando, setConfirmando] = useState(false);
  const v = consulta.data;
  const auto = (campo: string) => v?.camposAutomaticos.includes(campo) ?? false;

  return (
    <Modal
      open={veiculoId !== null}
      onClose={onClose}
      size="xl"
      icon="car"
      title={v ? descricaoVeiculo(v) : 'Detalhes do veículo'}
      description={v ? `Cadastrado em ${formatDateTime(v.criadoEm)}` : undefined}
      footer={
        v ? (
          <>
            <Button variant="danger-soft" onClick={() => setConfirmando(true)}>
              Excluir veículo
            </Button>
            <Button className="ml-auto" icon="edit" onClick={() => onEditar(v)}>
              Editar
            </Button>
            <Button variant="primary" onClick={onClose}>
              Fechar
            </Button>
          </>
        ) : undefined
      }
    >
      {consulta.isPending ? (
        <ListSkeleton rows={4} />
      ) : consulta.isError ? (
        <ErrorState
          title="Não foi possível carregar o veículo"
          message={errorMessage(consulta.error)}
          onRetry={() => void consulta.refetch()}
          retrying={consulta.isFetching}
        />
      ) : (
        v && (
          <div className="detalhes">
            <div className="detalhes-topo">
              <VehicleStateBadge state={v.estado} />
              {v.anuncioStatus === 'REMOVIDO' && <Badge tone="rose">Anúncio removido</Badge>}
              <FipeBadge diffPercent={v.fipe.diferencaPercentual} />
            </div>

            <section className="sec" aria-label="Dados do veículo">
              <h3 className="sec-title">Dados do veículo</h3>
              <dl className="dados">
                <Dado nome="Marca" auto={auto('marca')}>
                  {texto(v.marca)}
                </Dado>
                <Dado nome="Modelo" auto={auto('modelo')}>
                  {texto(v.modelo)}
                </Dado>
                <Dado nome="Versão" auto={auto('versao')}>
                  {texto(v.versao)}
                </Dado>
                <Dado nome="Ano" auto={auto('ano')}>
                  {texto(String(v.ano))}
                </Dado>
                <Dado nome="Câmbio" auto={auto('cambio')}>
                  <Value value={rotulo(CAMBIOS, v.cambio)} />
                </Dado>
                <Dado nome="Combustível" auto={auto('combustivel')}>
                  <Value value={rotulo(COMBUSTIVEIS, v.combustivel)} />
                </Dado>
                <Dado nome="Quilometragem" auto={auto('quilometragem')}>
                  <Value value={v.quilometragem} format={formatKm} />
                </Dado>
                <Dado nome="Cor" auto={auto('cor')}>
                  {texto(v.cor)}
                </Dado>
                <Dado nome="Valor anunciado" auto={auto('valorAnunciado')}>
                  <Value value={v.valorAnunciado} format={formatCurrency} />
                </Dado>
                <Dado nome="Valor desejado">
                  <Value value={v.valorDesejado} format={formatCurrency} />
                </Dado>
                <Dado nome="Vendedor ou empresa" auto={auto('vendedor')}>
                  {texto(v.vendedor)}
                </Dado>
                <Dado nome="Localização" auto={auto('localizacao')}>
                  {texto(v.localizacao)}
                </Dado>
                <Dado nome="Link do anúncio">
                  {v.linkAnuncio ? (
                    <a href={v.linkAnuncio} target="_blank" rel="noreferrer noopener">
                      Abrir anúncio
                    </a>
                  ) : (
                    <NotInformed />
                  )}
                </Dado>
                <Dado nome="Estado de conservação">
                  <Value value={rotulo(CONSERVACOES, v.estadoConservacao)} />
                </Dado>
                <Dado nome="Histórico de manutenção">
                  <Value value={rotulo(MANUTENCOES, v.historicoManutencao)} />
                </Dado>
                <Dado nome="Histórico de acidentes">
                  <Value value={rotulo(ACIDENTES, v.historicoAcidentes)} />
                </Dado>
                <Dado nome="Proprietários">
                  <Value value={v.quantidadeProprietarios} />
                </Dado>
                <Dado nome="Documentação">
                  <Value value={rotulo(DOCUMENTACOES, v.documentacao)} />
                </Dado>
                <Dado nome="Observações">{texto(v.observacoes)}</Dado>
              </dl>
            </section>

            <SecaoFipe v={v} />
            <Fotos veiculoId={v.id} fotos={v.fotos} />
            <HistoricoDoVeiculo veiculoId={v.id} />

            <ConfirmModal
              open={confirmando}
              onClose={() => setConfirmando(false)}
              title="Excluir este veículo?"
              loading={excluir.isPending}
              onConfirm={() =>
                excluir.mutate(v.id, {
                  onSuccess: () => {
                    setConfirmando(false);
                    notify.success('Veículo excluído');
                    onClose();
                  },
                })
              }
            >
              Os dados e as fotos do veículo serão apagados. O histórico de alterações e as
              comparações salvas continuam guardados.
            </ConfirmModal>
          </div>
        )
      )}
    </Modal>
  );
}
