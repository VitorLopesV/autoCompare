export type TipoRegistro = 'SIMULACAO' | 'PROPOSTA';
export type StatusProposta = 'EM_ANALISE' | 'APROVADA' | 'RECUSADA';

export const STATUS_PROPOSTA: { value: StatusProposta; label: string }[] = [
  { value: 'EM_ANALISE', label: 'Em análise' },
  { value: 'APROVADA', label: 'Aprovada' },
  { value: 'RECUSADA', label: 'Recusada' },
];

export const TIPOS: { value: TipoRegistro; label: string }[] = [
  { value: 'SIMULACAO', label: 'Simulação' },
  { value: 'PROPOSTA', label: 'Proposta' },
];

export type Resumo = { id: string; nome: string };

/** O que o sistema calculou (Tabela Price). Fica separado do que o usuário informou. */
export type Calculado = {
  valorFinanciado: number | null;
  valorParcela: number | null;
  totalParcelas: number | null;
  totalDesembolsado: number | null;
  totalJuros: number | null;
};

/** Os campos do topo são os valores informados (nulos quando não informados). */
export type Registro = {
  id: string;
  tipo: TipoRegistro;
  instituicao: Resumo | null;
  veiculo: Resumo | null;
  valorVeiculo: number;
  valorEntrada: number;
  valorFinanciado: number | null;
  taxaJurosMensal: number | null;
  quantidadeParcelas: number;
  valorParcela: number | null;
  status: StatusProposta | null;
  observacoes: string | null;
  calculado: Calculado;
  criadoEm: string;
  atualizadoEm: string;
};

export type RegistroEntrada = {
  tipo: TipoRegistro;
  instituicaoId: string | null;
  veiculoId: string | null;
  valorVeiculo: number | null;
  valorEntrada: number | null;
  valorFinanciado: number | null;
  taxaJurosMensal: number | null;
  quantidadeParcelas: number | null;
  valorParcela: number | null;
  status: StatusProposta | null;
  observacoes: string | null;
};

export type Instituicao = {
  id: string;
  nome: string;
  tipo: string | null;
  observacoes: string | null;
  criadoEm: string;
  atualizadoEm: string;
};

export type InstituicaoEntrada = {
  nome: string;
  tipo: string | null;
  observacoes: string | null;
};

/** Identificador curto mostrado na lista (os primeiros caracteres do id). */
export const codigoDoRegistro = (id: string) => `#${id.slice(0, 8).toUpperCase()}`;
