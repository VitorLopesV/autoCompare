import { useMemo, useState, type FormEvent } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { Alert, EmptyState, ErrorState, ListSkeleton } from '../components/Feedback';
import { VEHICLE_STATES, VehicleStateBadge, type VehicleState } from '../components/Badge';
import { Button, buttonClass } from '../components/Button';
import { Chip, Segmented } from '../components/Controls';
import { Field, TextInput } from '../components/Field';
import { useDisclosure } from '../components/Modal';
import { PageHeader } from '../layout/PageHeader';
import { ApiError, errorMessage } from '../lib/api';
import { formatCurrency } from '../lib/format';
import { fieldErrors } from '../lib/paging';
import { notify } from '../lib/toast';
import {
  useCompararDestaques,
  useCompararPontuacao,
  useSalvarComparacaoVeiculos,
  type ModoPontuacao,
  type Pesos,
  type TipoComparacao,
} from './Comparador/api';
import { ComparacoesSalvasVeiculos } from './Comparador/ComparacoesSalvasVeiculos';
import { ViewDestaques } from './Comparador/ViewDestaques';
import { CRITERIOS, rotuloDoCriterio, ViewPontuacao } from './Comparador/ViewPontuacao';
import { useTodosVeiculos } from './Veiculos/api';
import { descricaoVeiculo } from './Veiculos/labels';

const ESTADOS = Object.keys(VEHICLE_STATES) as VehicleState[];
/** Por padrão só entram veículos ainda em jogo. */
const ESTADOS_PADRAO: VehicleState[] = ['DISPONIVEL', 'EM_NEGOCIACAO'];
const PESOS_PADRAO: Record<string, number> = {
  DOCUMENTACAO: 20,
  ESTADO_CONSERVACAO: 20,
  HISTORICO_ACIDENTES: 15,
  HISTORICO_MANUTENCAO: 15,
  PROPRIETARIOS: 10,
  PRECO_FIPE: 10,
  QUILOMETRAGEM: 5,
  ANO: 5,
};

/** Painel Comparador: escolha veículos, compare com destaques ou pontuação e salve o resultado. */
export function ComparadorPage() {
  const [params, setParams] = useSearchParams();
  const todos = useTodosVeiculos();
  const salvas = useDisclosure();

  // Veículos escolhidos moram no endereço (?veiculos=id1,id2); sem repetição.
  const selecionados = useMemo(
    () => [...new Set((params.get('veiculos') ?? '').split(',').filter(Boolean))],
    [params],
  );
  const definirSelecao = (ids: string[]) =>
    setParams(
      (p) => {
        const novo = new URLSearchParams(p);
        if (ids.length > 0) novo.set('veiculos', ids.join(','));
        else novo.delete('veiculos');
        return novo;
      },
      { replace: true },
    );
  const alternar = (id: string) =>
    definirSelecao(
      selecionados.includes(id) ? selecionados.filter((x) => x !== id) : [...selecionados, id],
    );

  const [estados, setEstados] = useState<VehicleState[]>(ESTADOS_PADRAO);
  const [tipo, setTipo] = useState<TipoComparacao>('DESTAQUES');
  const [modo, setModo] = useState<ModoPontuacao>('PADRAO');
  const [pesosTexto, setPesosTexto] = useState<Record<string, string>>(
    Object.fromEntries(CRITERIOS.map((c) => [c, String(PESOS_PADRAO[c])])),
  );
  const [erroPesos, setErroPesos] = useState<string>();
  // O que foi de fato comparado (para salvar o mesmo resultado que está na tela).
  const [comparado, setComparado] = useState<{
    tipo: TipoComparacao;
    veiculoIds: string[];
    modo: ModoPontuacao;
    pesos?: Pesos;
  } | null>(null);

  const destaques = useCompararDestaques();
  const pontuacao = useCompararPontuacao();
  const salvar = useSalvarComparacaoVeiculos();
  const [nome, setNome] = useState('');
  const [erroNome, setErroNome] = useState<string>();
  const [salvou, setSalvou] = useState(false);

  const veiculos = todos.data?.itens ?? [];
  const visiveis = veiculos.filter((v) => estados.includes(v.estado));
  const descricoes = new Map(veiculos.map((v) => [v.id, descricaoVeiculo(v)]));
  const podeComparar = selecionados.length >= 2;

  const alternarEstado = (e: VehicleState) =>
    setEstados((atual) => (atual.includes(e) ? atual.filter((x) => x !== e) : [...atual, e]));

  const pesosNumericos = (): Pesos | null => {
    const pesos: Pesos = {};
    for (const c of CRITERIOS) {
      const n = Number((pesosTexto[c] ?? '').replace(',', '.'));
      if (!Number.isFinite(n) || n < 0 || pesosTexto[c]?.trim() === '') return null;
      pesos[c] = n;
    }
    return Object.values(pesos).some((n) => n > 0) ? pesos : null;
  };

  const comparar = () => {
    setSalvou(false);
    setErroNome(undefined);
    if (tipo === 'DESTAQUES') {
      pontuacao.reset();
      destaques.mutate(selecionados);
      setComparado({ tipo, veiculoIds: selecionados, modo: 'PADRAO' });
      return;
    }
    let pesos: Pesos | undefined;
    if (modo === 'PERSONALIZADO') {
      const lidos = pesosNumericos();
      if (!lidos) {
        setErroPesos('Informe pesos de 0 ou mais, com pelo menos um maior que zero.');
        return;
      }
      pesos = lidos;
    }
    setErroPesos(undefined);
    destaques.reset();
    pontuacao.mutate({ veiculoIds: selecionados, modo, pesos });
    setComparado({ tipo, veiculoIds: selecionados, modo, pesos });
  };

  const enviarSalvar = (e: FormEvent) => {
    e.preventDefault();
    if (!comparado) return;
    if (nome.trim() === '') {
      setErroNome('Dê um nome para a comparação.');
      return;
    }
    setErroNome(undefined);
    salvar.mutate(
      {
        nome: nome.trim(),
        tipo: comparado.tipo,
        veiculoIds: comparado.veiculoIds,
        ...(comparado.tipo === 'PONTUACAO' ? { modo: comparado.modo, pesos: comparado.pesos } : {}),
      },
      {
        onSuccess: () => {
          setSalvou(true);
          notify.success('Comparação salva', 'Você pode abri-la em "Comparações salvas".');
        },
        onError: (e2) => {
          const campos = e2 instanceof ApiError ? fieldErrors(e2.details) : {};
          if (campos.nome) setErroNome(campos.nome);
          else notify.error('Não foi possível salvar', errorMessage(e2));
        },
      },
    );
  };

  const consulta = tipo === 'DESTAQUES' ? destaques : pontuacao;
  const jaComparou = comparado !== null && comparado.tipo === tipo;

  return (
    <div className="page">
      <PageHeader
        title="Comparador"
        summary="Compare veículos lado a lado, com destaques ou pontuação."
        actions={
          <Button icon="scale" onClick={salvas.open}>
            Comparações salvas
          </Button>
        }
      />

      <section className="card" aria-label="Escolha dos veículos">
        <h2 className="t-h3">Veículos</h2>
        <div className="chips" role="group" aria-label="Estados exibidos">
          {ESTADOS.map((e) => (
            <Chip
              key={e}
              pressed={estados.includes(e)}
              dotColor={VEHICLE_STATES[e].color}
              onClick={() => alternarEstado(e)}
            >
              {VEHICLE_STATES[e].label}
            </Chip>
          ))}
        </div>

        {todos.isPending ? (
          <ListSkeleton rows={4} />
        ) : todos.isError ? (
          <ErrorState
            title="Não foi possível carregar os veículos"
            message={errorMessage(todos.error)}
            onRetry={() => void todos.refetch()}
            retrying={todos.isFetching}
          />
        ) : veiculos.length === 0 ? (
          <EmptyState
            hero
            icon="scale"
            title="Escolha os veículos para comparar"
            actions={
              <Link to="/veiculos" className={buttonClass({ variant: 'primary' })}>
                Ver veículos
              </Link>
            }
          >
            Cadastre veículos primeiro. A comparação começa com 2 veículos e não há limite máximo.
          </EmptyState>
        ) : visiveis.length === 0 ? (
          <p className="muted">
            Nenhum veículo com os estados escolhidos. Marque outro estado acima para ver mais.
          </p>
        ) : (
          <ul className="lista-simples">
            {visiveis.map((v) => (
              <li key={v.id} className="lista-simples-item">
                <label className="sel-item">
                  <input
                    type="checkbox"
                    className="cb"
                    checked={selecionados.includes(v.id)}
                    onChange={() => alternar(v.id)}
                    aria-label={`Selecionar ${descricaoVeiculo(v)}`}
                  />
                  <span>
                    <strong>{descricaoVeiculo(v)}</strong>
                    <span className="muted t-cap"> · {formatCurrency(v.valorAnunciado)}</span>
                  </span>
                </label>
                <VehicleStateBadge state={v.estado} />
              </li>
            ))}
          </ul>
        )}
      </section>

      <section className="card selbar" role="region" aria-label="Veículos selecionados">
        <span>
          {selecionados.length === 1
            ? '1 veículo selecionado'
            : `${selecionados.length} veículos selecionados`}
        </span>
        <div className="chips">
          {selecionados.map((id) => (
            <Chip key={id} onRemove={() => alternar(id)}>
              {descricoes.get(id) ?? 'Veículo'}
            </Chip>
          ))}
        </div>
        {selecionados.length > 0 && (
          <Button className="ml-auto" variant="ghost" onClick={() => definirSelecao([])}>
            Limpar seleção
          </Button>
        )}
      </section>

      <section className="card" aria-label="Tipo de comparação">
        <Segmented<TipoComparacao>
          label="Tipo de comparação"
          value={tipo}
          onChange={setTipo}
          options={[
            { value: 'DESTAQUES', label: 'Destaques', icon: 'table' },
            { value: 'PONTUACAO', label: 'Pontuação', icon: 'scale' },
          ]}
        />

        {tipo === 'PONTUACAO' && (
          <div className="detalhes">
            <Segmented<ModoPontuacao>
              label="Modo de pontuação"
              value={modo}
              onChange={setModo}
              options={[
                { value: 'PADRAO', label: 'Pesos padrão' },
                { value: 'PERSONALIZADO', label: 'Pesos personalizados' },
              ]}
            />
            {modo === 'PADRAO' ? (
              <ul className="pesos-lista" aria-label="Pesos padrão">
                {CRITERIOS.map((c) => (
                  <li key={c}>
                    <span>{rotuloDoCriterio(c)}</span>
                    <strong className="num">{PESOS_PADRAO[c]}%</strong>
                  </li>
                ))}
              </ul>
            ) : (
              <div className="pesos-form" role="group" aria-label="Pesos personalizados">
                {CRITERIOS.map((c) => (
                  <Field key={c} label={rotuloDoCriterio(c)}>
                    <TextInput
                      inputMode="decimal"
                      value={pesosTexto[c]}
                      onChange={(e) => setPesosTexto({ ...pesosTexto, [c]: e.target.value })}
                    />
                  </Field>
                ))}
                {erroPesos && <Alert tone="err">{erroPesos}</Alert>}
                <p className="muted t-cap">
                  Os pesos são ajustados para somar 100%; o resultado mostra os valores usados.
                </p>
              </div>
            )}
          </div>
        )}

        <Button
          variant="primary"
          icon="scale"
          disabled={!podeComparar}
          title={podeComparar ? undefined : 'Selecione ao menos 2 veículos'}
          loading={consulta.isPending && jaComparou}
          onClick={comparar}
        >
          Comparar
        </Button>
        {!podeComparar && (
          <p className="muted t-cap">A comparação começa com 2 veículos. Não há limite máximo.</p>
        )}
      </section>

      {jaComparou && consulta.isError && (
        <ErrorState
          title="Não foi possível comparar os veículos"
          message={errorMessage(consulta.error)}
          onRetry={comparar}
        />
      )}
      {jaComparou && consulta.isPending && <ListSkeleton rows={4} />}

      {jaComparou && tipo === 'DESTAQUES' && destaques.data && (
        <section className="card" aria-label="Resultado da comparação">
          <ViewDestaques resultado={destaques.data} />
        </section>
      )}
      {jaComparou && tipo === 'PONTUACAO' && pontuacao.data && (
        <section className="card" aria-label="Resultado da comparação">
          <ViewPontuacao resultado={pontuacao.data} />
        </section>
      )}

      {jaComparou && consulta.isSuccess && (
        <section className="card" aria-label="Salvar comparação">
          {salvou ? (
            <Alert tone="ok">Comparação salva com os valores de agora.</Alert>
          ) : (
            <form onSubmit={enviarSalvar} noValidate className="form-actions">
              <Field label="Nome da comparação" error={erroNome}>
                <TextInput
                  value={nome}
                  onChange={(e) => setNome(e.target.value)}
                  maxLength={160}
                  placeholder="Ex.: Sedãs até 120 mil"
                />
              </Field>
              <Button type="submit" icon="check" loading={salvar.isPending}>
                Salvar comparação
              </Button>
            </form>
          )}
        </section>
      )}

      <ComparacoesSalvasVeiculos open={salvas.isOpen} onClose={salvas.close} />
    </div>
  );
}
