import { useState, type FormEvent } from 'react';
import { Button } from '../../components/Button';
import { Alert } from '../../components/Feedback';
import { Field, Select, TextArea, TextInput } from '../../components/Field';
import { Modal } from '../../components/Modal';
import { CalculatedValue, Value } from '../../components/Values';
import { ApiError, errorMessage } from '../../lib/api';
import { formatCurrency } from '../../lib/format';
import { parseDecimal, parseInteger, toInputText } from '../../lib/number';
import { fieldErrors } from '../../lib/paging';
import { notify } from '../../lib/toast';
import { useTodosVeiculos } from '../Veiculos/api';
import { descricaoVeiculo } from '../Veiculos/labels';
import { useInstituicoes, useSalvarRegistro } from './api';
import {
  STATUS_PROPOSTA,
  type Registro,
  type RegistroEntrada,
  type StatusProposta,
  type TipoRegistro,
} from './types';

type Valores = {
  instituicaoId: string;
  veiculoId: string;
  valorVeiculo: string;
  valorEntrada: string;
  valorFinanciado: string;
  taxaJurosMensal: string;
  quantidadeParcelas: string;
  valorParcela: string;
  status: string;
  observacoes: string;
};

const VAZIO: Valores = {
  instituicaoId: '',
  veiculoId: '',
  valorVeiculo: '',
  valorEntrada: '',
  valorFinanciado: '',
  taxaJurosMensal: '',
  quantidadeParcelas: '',
  valorParcela: '',
  status: 'EM_ANALISE',
  observacoes: '',
};

function doRegistro(r: Registro): Valores {
  return {
    instituicaoId: r.instituicao?.id ?? '',
    veiculoId: r.veiculo?.id ?? '',
    valorVeiculo: toInputText(r.valorVeiculo),
    valorEntrada: toInputText(r.valorEntrada),
    valorFinanciado: toInputText(r.valorFinanciado),
    taxaJurosMensal: toInputText(r.taxaJurosMensal),
    quantidadeParcelas: toInputText(r.quantidadeParcelas),
    valorParcela: toInputText(r.valorParcela),
    status: r.status ?? 'EM_ANALISE',
    observacoes: r.observacoes ?? '',
  };
}

/** Campos obrigatórios de cada tipo e a mensagem de cada um. */
function obrigatorios(tipo: TipoRegistro): Partial<Record<keyof Valores, string>> {
  const comuns = {
    valorVeiculo: 'Informe o valor do veículo.',
    valorEntrada: 'Informe o valor de entrada.',
    quantidadeParcelas: 'Informe a quantidade de parcelas.',
  };
  return tipo === 'SIMULACAO'
    ? { ...comuns, taxaJurosMensal: 'Informe a taxa de juros mensal.' }
    : {
        ...comuns,
        instituicaoId: 'Informe a instituição financeira.',
        valorFinanciado: 'Informe o valor financiado.',
        valorParcela: 'Informe o valor da parcela.',
      };
}

function validar(tipo: TipoRegistro, v: Valores) {
  const erros: Record<string, string> = {};
  for (const [campo, mensagem] of Object.entries(obrigatorios(tipo))) {
    if (v[campo as keyof Valores].trim() === '') erros[campo] = mensagem;
  }
  const decimal = (campo: keyof Valores, rotulo: string, positivo: boolean) => {
    if (erros[campo] || v[campo].trim() === '') return;
    const n = parseDecimal(v[campo]);
    if (n === null) erros[campo] = 'Use um valor numérico.';
    else if (positivo && n <= 0) erros[campo] = `${rotulo} deve ser maior que zero.`;
    else if (n < 0) erros[campo] = `${rotulo} não pode ser negativo.`;
  };
  decimal('valorVeiculo', 'O valor do veículo', true);
  decimal('valorEntrada', 'A entrada', false);
  decimal('valorFinanciado', 'O valor financiado', true);
  decimal('taxaJurosMensal', 'A taxa', false);
  decimal('valorParcela', 'O valor da parcela', true);
  if (!erros.quantidadeParcelas && v.quantidadeParcelas.trim() !== '') {
    const n = parseInteger(v.quantidadeParcelas);
    if (n === null || n <= 0) erros.quantidadeParcelas = 'Use um número inteiro maior que zero.';
  }
  const veiculo = parseDecimal(v.valorVeiculo);
  const entrada = parseDecimal(v.valorEntrada);
  if (
    tipo === 'SIMULACAO' &&
    !erros.valorEntrada &&
    veiculo !== null &&
    entrada !== null &&
    entrada >= veiculo
  )
    erros.valorEntrada = 'A entrada deve ser menor que o valor do veículo.';
  return erros;
}

function paraEntrada(tipo: TipoRegistro, v: Valores): RegistroEntrada {
  const proposta = tipo === 'PROPOSTA';
  return {
    tipo,
    instituicaoId: v.instituicaoId || null,
    veiculoId: v.veiculoId || null,
    valorVeiculo: parseDecimal(v.valorVeiculo),
    valorEntrada: parseDecimal(v.valorEntrada),
    // Na simulação o sistema calcula valor financiado e parcela: nunca são enviados.
    valorFinanciado: proposta ? parseDecimal(v.valorFinanciado) : null,
    taxaJurosMensal: parseDecimal(v.taxaJurosMensal),
    quantidadeParcelas: parseInteger(v.quantidadeParcelas),
    valorParcela: proposta ? parseDecimal(v.valorParcela) : null,
    status: proposta ? (v.status as StatusProposta) : null,
    observacoes: v.observacoes.trim() === '' ? null : v.observacoes.trim(),
  };
}

/** Resultados que o sistema calculou: sempre com o selo ƒx, separados do que foi informado. */
export function ResultadosCalculados({ registro }: { registro: Registro }) {
  const c = registro.calculado;
  return (
    <section className="sec" aria-label="Resultados calculados">
      <h3 className="sec-title">Resultados calculados pelo sistema</h3>
      <dl className="dados">
        <div className="dado">
          <dt className="muted t-cap">Valor financiado</dt>
          <dd>
            <CalculatedValue value={c.valorFinanciado} format={formatCurrency} />
          </dd>
        </div>
        <div className="dado">
          <dt className="muted t-cap">Valor da parcela</dt>
          <dd>
            <CalculatedValue value={c.valorParcela} format={formatCurrency} />
          </dd>
        </div>
        <div className="dado">
          <dt className="muted t-cap">Total das parcelas</dt>
          <dd>
            <CalculatedValue value={c.totalParcelas} format={formatCurrency} />
          </dd>
        </div>
        <div className="dado">
          <dt className="muted t-cap">Total desembolsado</dt>
          <dd>
            <CalculatedValue value={c.totalDesembolsado} format={formatCurrency} />
          </dd>
        </div>
        <div className="dado">
          <dt className="muted t-cap">Total de juros</dt>
          <dd>
            <CalculatedValue value={c.totalJuros} format={formatCurrency} />
          </dd>
        </div>
      </dl>
    </section>
  );
}

/** Informado pelo usuário, mostrado exatamente como foi cadastrado (propostas). */
function ValoresInformados({ registro }: { registro: Registro }) {
  return (
    <p className="muted t-cap">
      Valores informados da proposta: financiado{' '}
      <Value value={registro.valorFinanciado} format={formatCurrency} />, parcela{' '}
      <Value value={registro.valorParcela} format={formatCurrency} />. Eles não são recalculados.
    </p>
  );
}

/** Simulação própria ou proposta recebida: cadastro e edição. */
export function RegistroFormModal({
  open,
  onClose,
  tipo,
  registro,
}: {
  open: boolean;
  onClose: () => void;
  tipo: TipoRegistro;
  /** Quando vem, é edição. */
  registro?: Registro | null;
}) {
  const salvar = useSalvarRegistro();
  const instituicoes = useInstituicoes();
  const veiculos = useTodosVeiculos();
  const [valores, setValores] = useState<Valores>(registro ? doRegistro(registro) : VAZIO);
  const [erros, setErros] = useState<Record<string, string>>({});
  const [errosServidor, setErrosServidor] = useState<Record<string, string>>({});
  const [salvo, setSalvo] = useState<Registro | null>(null);
  const edicao = Boolean(registro);
  const proposta = tipo === 'PROPOSTA';
  const todos = { ...errosServidor, ...erros };
  const exigidos = obrigatorios(tipo);

  const mudar = (campo: keyof Valores) => (e: { target: { value: string } }) => {
    setValores((v) => ({ ...v, [campo]: e.target.value }));
    setErros((atual) => {
      const { [campo]: _tirado, ...resto } = atual;
      void _tirado;
      return resto;
    });
    setErrosServidor((atual) => {
      const { [campo]: _tirado, ...resto } = atual;
      void _tirado;
      return resto;
    });
  };

  const enviar = (e: FormEvent) => {
    e.preventDefault();
    const encontrados = validar(tipo, valores);
    setErros(encontrados);
    if (Object.keys(encontrados).length > 0) return;
    salvar.mutate(
      { id: registro?.id, entrada: paraEntrada(tipo, valores) },
      {
        onSuccess: (r) => {
          notify.success(
            edicao
              ? 'Registro atualizado'
              : proposta
                ? 'Proposta cadastrada'
                : 'Simulação cadastrada',
          );
          // Simulação: mostra os resultados calculados antes de fechar.
          if (tipo === 'SIMULACAO') setSalvo(r);
          else onClose();
        },
        onError: (erro) => {
          const campos = erro instanceof ApiError ? fieldErrors(erro.details) : {};
          if (Object.keys(campos).length > 0) setErrosServidor(campos);
          else notify.error('Não foi possível salvar', errorMessage(erro));
        },
      },
    );
  };

  const titulo = `${edicao ? 'Editar' : proposta ? 'Nova' : 'Nova'} ${proposta ? 'proposta recebida' : 'simulação'}`;
  const exibido = salvo ?? registro ?? null;

  return (
    <Modal
      open={open}
      onClose={onClose}
      size="lg"
      icon="calculator"
      tone={proposta ? 'brand' : 'blue'}
      title={titulo}
      description={
        proposta
          ? 'Os valores informados ficam exatamente como você cadastrar.'
          : 'O sistema calcula valor financiado, parcela e totais.'
      }
      dismissible={!salvar.isPending}
    >
      {salvo ? (
        <div className="veiculo-form">
          <Alert tone="ok">Simulação salva. Estes são os resultados calculados:</Alert>
          <ResultadosCalculados registro={salvo} />
          <div className="form-actions">
            <Button variant="primary" className="ml-auto" onClick={onClose}>
              Fechar
            </Button>
          </div>
        </div>
      ) : (
        <form onSubmit={enviar} noValidate className="veiculo-form">
          {Object.keys(todos).length > 0 && (
            <Alert tone="err">Revise os campos marcados antes de salvar.</Alert>
          )}
          <div className="form-grid">
            <Field
              label="Instituição financeira"
              required={'instituicaoId' in exigidos}
              error={todos.instituicaoId}
            >
              <Select value={valores.instituicaoId} onChange={mudar('instituicaoId')}>
                <option value="">{proposta ? 'Selecione…' : 'Sem instituição'}</option>
                {instituicoes.data?.map((i) => (
                  <option key={i.id} value={i.id}>
                    {i.nome}
                  </option>
                ))}
              </Select>
            </Field>
            <Field label="Veículo relacionado" error={todos.veiculoId}>
              <Select value={valores.veiculoId} onChange={mudar('veiculoId')}>
                <option value="">Nenhum veículo</option>
                {veiculos.data?.itens.map((v) => (
                  <option key={v.id} value={v.id}>
                    {descricaoVeiculo(v)}
                  </option>
                ))}
              </Select>
            </Field>
            <Field label="Valor do veículo" required error={todos.valorVeiculo}>
              <TextInput
                value={valores.valorVeiculo}
                onChange={mudar('valorVeiculo')}
                inputMode="decimal"
                prefix="R$"
              />
            </Field>
            <Field label="Valor de entrada" required error={todos.valorEntrada}>
              <TextInput
                value={valores.valorEntrada}
                onChange={mudar('valorEntrada')}
                inputMode="decimal"
                prefix="R$"
              />
            </Field>
            {proposta && (
              <Field label="Valor financiado" required error={todos.valorFinanciado}>
                <TextInput
                  value={valores.valorFinanciado}
                  onChange={mudar('valorFinanciado')}
                  inputMode="decimal"
                  prefix="R$"
                />
              </Field>
            )}
            <Field
              label="Taxa de juros mensal"
              required={!proposta}
              error={todos.taxaJurosMensal}
              hint={proposta ? 'Opcional na proposta.' : undefined}
            >
              <TextInput
                value={valores.taxaJurosMensal}
                onChange={mudar('taxaJurosMensal')}
                inputMode="decimal"
                suffix="% ao mês"
              />
            </Field>
            <Field label="Quantidade de parcelas" required error={todos.quantidadeParcelas}>
              <TextInput
                value={valores.quantidadeParcelas}
                onChange={mudar('quantidadeParcelas')}
                inputMode="numeric"
              />
            </Field>
            {proposta && (
              <Field label="Valor da parcela" required error={todos.valorParcela}>
                <TextInput
                  value={valores.valorParcela}
                  onChange={mudar('valorParcela')}
                  inputMode="decimal"
                  prefix="R$"
                />
              </Field>
            )}
            {proposta && (
              <Field label="Status da proposta" error={todos.status}>
                <Select value={valores.status} onChange={mudar('status')}>
                  {STATUS_PROPOSTA.map((s) => (
                    <option key={s.value} value={s.value}>
                      {s.label}
                    </option>
                  ))}
                </Select>
              </Field>
            )}
          </div>
          <Field label="Observações" error={todos.observacoes}>
            <TextArea value={valores.observacoes} onChange={mudar('observacoes')} rows={3} />
          </Field>

          {exibido && !proposta && <ResultadosCalculados registro={exibido} />}
          {exibido && proposta && <ValoresInformados registro={exibido} />}

          <div className="form-actions">
            <Button
              variant="ghost"
              className="ml-auto"
              onClick={onClose}
              disabled={salvar.isPending}
            >
              Cancelar
            </Button>
            <Button type="submit" variant="primary" icon="check" loading={salvar.isPending}>
              {edicao ? 'Salvar alterações' : proposta ? 'Cadastrar proposta' : 'Calcular e salvar'}
            </Button>
          </div>
        </form>
      )}
    </Modal>
  );
}
