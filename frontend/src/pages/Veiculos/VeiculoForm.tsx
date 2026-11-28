import { useState, type FormEvent } from 'react';
import { Button } from '../../components/Button';
import { Alert } from '../../components/Feedback';
import { Field, Select, TextArea, TextInput } from '../../components/Field';
import { parseDecimal, parseInteger, toInputText } from '../../lib/number';
import {
  ACIDENTES,
  CAMBIOS,
  COMBUSTIVEIS,
  CONSERVACOES,
  DOCUMENTACOES,
  MANUTENCOES,
  OBRIGATORIOS,
  type Opcao,
} from './labels';
import type { Veiculo, VeiculoEntrada } from './types';

/** Valores do formulário: tudo texto, como o usuário digita. */
export type ValoresForm = {
  marca: string;
  modelo: string;
  versao: string;
  ano: string;
  cambio: string;
  combustivel: string;
  quilometragem: string;
  cor: string;
  valorAnunciado: string;
  vendedor: string;
  linkAnuncio: string;
  valorDesejado: string;
  localizacao: string;
  estadoConservacao: string;
  historicoManutencao: string;
  historicoAcidentes: string;
  quantidadeProprietarios: string;
  documentacao: string;
  observacoes: string;
};

export const FORM_VAZIO: ValoresForm = {
  marca: '',
  modelo: '',
  versao: '',
  ano: '',
  cambio: '',
  combustivel: '',
  quilometragem: '',
  cor: '',
  valorAnunciado: '',
  vendedor: '',
  linkAnuncio: '',
  valorDesejado: '',
  localizacao: '',
  estadoConservacao: '',
  historicoManutencao: '',
  historicoAcidentes: '',
  quantidadeProprietarios: '',
  documentacao: '',
  observacoes: '',
};

export function valoresDoVeiculo(v: Veiculo): ValoresForm {
  return {
    marca: v.marca,
    modelo: v.modelo,
    versao: v.versao ?? '',
    ano: toInputText(v.ano),
    cambio: v.cambio,
    combustivel: v.combustivel,
    quilometragem: toInputText(v.quilometragem),
    cor: v.cor,
    valorAnunciado: toInputText(v.valorAnunciado),
    vendedor: v.vendedor,
    linkAnuncio: v.linkAnuncio ?? '',
    valorDesejado: toInputText(v.valorDesejado),
    localizacao: v.localizacao ?? '',
    estadoConservacao: v.estadoConservacao ?? '',
    historicoManutencao: v.historicoManutencao ?? '',
    historicoAcidentes: v.historicoAcidentes ?? '',
    quantidadeProprietarios: toInputText(v.quantidadeProprietarios),
    documentacao: v.documentacao ?? '',
    observacoes: v.observacoes ?? '',
  };
}

const texto = (s: string) => (s.trim() === '' ? null : s.trim());
const lista = <T extends string>(s: string) => (s === '' ? null : (s as T));

/** Valores digitados → corpo da API. Campo vazio vira `null`; nunca zero. */
export function paraEntrada(
  v: ValoresForm,
  camposAutomaticos: string[],
  fotosImportadas: string[],
): VeiculoEntrada {
  return {
    marca: v.marca.trim(),
    modelo: v.modelo.trim(),
    versao: texto(v.versao),
    ano: parseInteger(v.ano),
    cambio: lista(v.cambio),
    combustivel: lista(v.combustivel),
    quilometragem: parseInteger(v.quilometragem),
    cor: v.cor.trim(),
    valorAnunciado: parseDecimal(v.valorAnunciado),
    vendedor: v.vendedor.trim(),
    linkAnuncio: texto(v.linkAnuncio),
    valorDesejado: parseDecimal(v.valorDesejado),
    localizacao: texto(v.localizacao),
    estadoConservacao: lista(v.estadoConservacao),
    historicoManutencao: lista(v.historicoManutencao),
    historicoAcidentes: lista(v.historicoAcidentes),
    quantidadeProprietarios: parseInteger(v.quantidadeProprietarios),
    documentacao: lista(v.documentacao),
    observacoes: texto(v.observacoes),
    camposAutomaticos,
    fotosImportadas,
  };
}

/** Erros por campo: obrigatórios vazios e números que não deram para ler. */
export function validar(v: ValoresForm): Record<string, string> {
  const erros: Record<string, string> = {};
  for (const [campo, mensagem] of Object.entries(OBRIGATORIOS)) {
    if (v[campo as keyof ValoresForm].trim() === '') erros[campo] = mensagem;
  }
  const numero = (campo: keyof ValoresForm, ok: boolean, mensagem: string) => {
    if (!erros[campo] && v[campo].trim() !== '' && !ok) erros[campo] = mensagem;
  };
  numero('ano', parseInteger(v.ano) !== null, 'Use um ano com 4 dígitos.');
  const ano = parseInteger(v.ano);
  if (!erros.ano && ano !== null && (ano < 1900 || ano > 2100)) erros.ano = 'Ano inválido.';
  numero('quilometragem', parseInteger(v.quilometragem) !== null, 'Use só números.');
  numero('valorAnunciado', parseDecimal(v.valorAnunciado) !== null, 'Use um valor em reais.');
  const preco = parseDecimal(v.valorAnunciado);
  if (!erros.valorAnunciado && preco !== null && preco <= 0)
    erros.valorAnunciado = 'O valor anunciado deve ser maior que zero.';
  numero('valorDesejado', parseDecimal(v.valorDesejado) !== null, 'Use um valor em reais.');
  const desejado = parseDecimal(v.valorDesejado);
  if (!erros.valorDesejado && desejado !== null && desejado <= 0)
    erros.valorDesejado = 'O valor desejado deve ser maior que zero.';
  numero(
    'quantidadeProprietarios',
    parseInteger(v.quantidadeProprietarios) !== null,
    'Use um número inteiro.',
  );
  const donos = parseInteger(v.quantidadeProprietarios);
  if (!erros.quantidadeProprietarios && donos !== null && donos < 1)
    erros.quantidadeProprietarios = 'Informe 1 ou mais proprietários.';
  return erros;
}

function OpcoesLista<T extends string>({ opcoes }: { opcoes: Opcao<T>[] }) {
  return (
    <>
      <option value="">Selecione…</option>
      {opcoes.map((o) => (
        <option key={o.value} value={o.value}>
          {o.label}
        </option>
      ))}
    </>
  );
}

type Props = {
  inicial: ValoresForm;
  /** Campos obtidos do anúncio: ficam identificados até o usuário mudar o valor. */
  camposAutomaticos?: string[];
  /** Fotos do anúncio já baixadas (envio junto com o cadastro). */
  fotosImportadas?: { token: string; nomeOriginal: string }[];
  /** Erros que vieram do servidor (por campo). */
  errosServidor?: Record<string, string>;
  /** Aviso geral acima do formulário (importação parcial, por exemplo). */
  aviso?: string;
  salvando: boolean;
  rotuloSalvar: string;
  onSalvar: (entrada: VeiculoEntrada) => void;
  onCancelar: () => void;
  /** Mostra "Voltar" no lugar de "Cancelar". */
  idForm: string;
};

/**
 * Formulário único do veículo: cadastro manual, importação (revisão antes de salvar) e edição.
 * O botão de salvar só envia quando todos os 9 campos obrigatórios estão preenchidos.
 */
export function VeiculoForm({
  inicial,
  camposAutomaticos = [],
  fotosImportadas = [],
  errosServidor = {},
  aviso,
  salvando,
  rotuloSalvar,
  onSalvar,
  onCancelar,
  idForm,
}: Props) {
  const [valores, setValores] = useState(inicial);
  const [automaticos, setAutomaticos] = useState(camposAutomaticos);
  const [erros, setErros] = useState<Record<string, string>>({});
  const [tentou, setTentou] = useState(false);

  const todosErros = { ...errosServidor, ...erros };

  const mudar = (campo: keyof ValoresForm, valor: string) => {
    setValores((v) => ({ ...v, [campo]: valor }));
    // O usuário mexeu: o campo deixa de ser "do anúncio".
    setAutomaticos((a) => a.filter((c) => c !== campo));
    if (tentou) {
      setErros((e) => {
        const { [campo]: _removido, ...resto } = e;
        void _removido;
        return resto;
      });
    }
  };

  const enviar = (e: FormEvent) => {
    e.preventDefault();
    setTentou(true);
    const encontrados = validar(valores);
    setErros(encontrados);
    if (Object.keys(encontrados).length > 0) return;
    onSalvar(
      paraEntrada(
        valores,
        automaticos,
        fotosImportadas.map((f) => f.token),
      ),
    );
  };

  const origem = (campo: keyof ValoresForm) => (automaticos.includes(campo) ? 'auto' : undefined);
  const ligacao = (campo: keyof ValoresForm) => ({
    value: valores[campo],
    onChange: (e: { target: { value: string } }) => mudar(campo, e.target.value),
  });
  const quantosFaltam = Object.keys(validar(valores)).filter((c) => c in OBRIGATORIOS).length;

  return (
    <form id={idForm} onSubmit={enviar} noValidate className="veiculo-form">
      {aviso && <Alert tone="warn">{aviso}</Alert>}
      {tentou && Object.keys(todosErros).length > 0 && (
        <Alert tone="err">Revise os campos marcados antes de salvar.</Alert>
      )}

      <section className="sec" aria-label="Dados obrigatórios">
        <h3 className="sec-title">Dados do anúncio</h3>
        <div className="form-grid">
          <Field label="Marca" required error={todosErros.marca} source={origem('marca')}>
            <TextInput {...ligacao('marca')} maxLength={80} autoComplete="off" />
          </Field>
          <Field label="Modelo" required error={todosErros.modelo} source={origem('modelo')}>
            <TextInput {...ligacao('modelo')} maxLength={120} autoComplete="off" />
          </Field>
          <Field label="Versão" error={todosErros.versao} source={origem('versao')}>
            <TextInput {...ligacao('versao')} maxLength={120} autoComplete="off" />
          </Field>
          <Field label="Ano" required error={todosErros.ano} source={origem('ano')}>
            <TextInput {...ligacao('ano')} inputMode="numeric" maxLength={4} />
          </Field>
          <Field label="Câmbio" required error={todosErros.cambio} source={origem('cambio')}>
            <Select {...ligacao('cambio')}>
              <OpcoesLista opcoes={CAMBIOS} />
            </Select>
          </Field>
          <Field
            label="Combustível"
            required
            error={todosErros.combustivel}
            source={origem('combustivel')}
          >
            <Select {...ligacao('combustivel')}>
              <OpcoesLista opcoes={COMBUSTIVEIS} />
            </Select>
          </Field>
          <Field
            label="Quilometragem"
            required
            error={todosErros.quilometragem}
            source={origem('quilometragem')}
          >
            <TextInput {...ligacao('quilometragem')} inputMode="numeric" suffix="km" />
          </Field>
          <Field label="Cor" required error={todosErros.cor} source={origem('cor')}>
            <TextInput {...ligacao('cor')} maxLength={40} autoComplete="off" />
          </Field>
          <Field
            label="Valor anunciado"
            required
            error={todosErros.valorAnunciado}
            source={origem('valorAnunciado')}
          >
            <TextInput {...ligacao('valorAnunciado')} inputMode="decimal" prefix="R$" />
          </Field>
          <Field
            label="Vendedor ou empresa"
            required
            error={todosErros.vendedor}
            source={origem('vendedor')}
          >
            <TextInput {...ligacao('vendedor')} maxLength={160} autoComplete="off" />
          </Field>
          <Field label="Link do anúncio" error={todosErros.linkAnuncio}>
            <TextInput {...ligacao('linkAnuncio')} type="url" inputMode="url" maxLength={1000} />
          </Field>
          <Field label="Localização" error={todosErros.localizacao} source={origem('localizacao')}>
            <TextInput {...ligacao('localizacao')} maxLength={160} autoComplete="off" />
          </Field>
        </div>
      </section>

      <section className="sec" aria-label="Avaliação">
        <h3 className="sec-title">Sua avaliação (opcional)</h3>
        <div className="form-grid">
          <Field
            label="Valor desejado por negociação"
            error={todosErros.valorDesejado}
            hint="Não entra na comparação com a FIPE."
          >
            <TextInput {...ligacao('valorDesejado')} inputMode="decimal" prefix="R$" />
          </Field>
          <Field label="Proprietários" error={todosErros.quantidadeProprietarios}>
            <TextInput {...ligacao('quantidadeProprietarios')} inputMode="numeric" />
          </Field>
          <Field label="Estado de conservação" error={todosErros.estadoConservacao}>
            <Select {...ligacao('estadoConservacao')}>
              <OpcoesLista opcoes={CONSERVACOES} />
            </Select>
          </Field>
          <Field label="Histórico de manutenção" error={todosErros.historicoManutencao}>
            <Select {...ligacao('historicoManutencao')}>
              <OpcoesLista opcoes={MANUTENCOES} />
            </Select>
          </Field>
          <Field label="Histórico de acidentes" error={todosErros.historicoAcidentes}>
            <Select {...ligacao('historicoAcidentes')}>
              <OpcoesLista opcoes={ACIDENTES} />
            </Select>
          </Field>
          <Field label="Documentação" error={todosErros.documentacao}>
            <Select {...ligacao('documentacao')}>
              <OpcoesLista opcoes={DOCUMENTACOES} />
            </Select>
          </Field>
        </div>
        <Field label="Observações" error={todosErros.observacoes}>
          <TextArea {...ligacao('observacoes')} rows={3} />
        </Field>
      </section>

      <div className="form-actions">
        <span className="muted t-cap" aria-live="polite">
          {quantosFaltam > 0
            ? `${quantosFaltam} ${quantosFaltam === 1 ? 'campo obrigatório falta' : 'campos obrigatórios faltam'}`
            : 'Todos os campos obrigatórios preenchidos'}
        </span>
        <Button variant="ghost" className="ml-auto" onClick={onCancelar} disabled={salvando}>
          Cancelar
        </Button>
        <Button type="submit" variant="primary" icon="check" loading={salvando}>
          {rotuloSalvar}
        </Button>
      </div>
    </form>
  );
}
