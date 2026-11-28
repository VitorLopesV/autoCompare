import type { VehicleState } from '../../components/Badge';

export type Cambio = 'MANUAL' | 'AUTOMATICO' | 'CVT' | 'AUTOMATIZADO';
export type Combustivel =
  'GASOLINA' | 'ETANOL' | 'FLEX' | 'DIESEL' | 'ELETRICO' | 'HIBRIDO' | 'GNV';
export type EstadoConservacao = 'EXCELENTE' | 'BOM' | 'REGULAR' | 'RUIM';
export type HistoricoManutencao = 'COMPLETO' | 'BOM' | 'PARCIAL' | 'SEM_HISTORICO';
export type HistoricoAcidentes = 'SEM_ACIDENTES' | 'LEVES' | 'MODERADOS' | 'GRAVES';
export type Documentacao = 'REGULAR' | 'COM_PENDENCIAS' | 'IRREGULAR';
export type ClassificacaoFipe = 'ACIMA' | 'ABAIXO' | 'IGUAL' | 'INDISPONIVEL';
export type OrigemDado = 'USUARIO' | 'AUTOMATICO';
export type OrigemAlteracao = 'MANUAL' | 'BOT';

export type Fipe = {
  valor: number | null;
  mesReferencia: string | null;
  diferencaValor: number | null;
  diferencaPercentual: number | null;
  classificacao: ClassificacaoFipe;
  atualizadoEm: string | null;
};

export type Foto = {
  id: string;
  nomeOriginal: string;
  tipoConteudo: string;
  tamanhoBytes: number;
  ordem: number;
  origem: OrigemDado;
};

export type Veiculo = {
  id: string;
  marca: string;
  modelo: string;
  versao: string | null;
  ano: number;
  cambio: Cambio;
  combustivel: Combustivel;
  quilometragem: number;
  cor: string;
  valorAnunciado: number;
  vendedor: string;
  estado: VehicleState;
  linkAnuncio: string | null;
  valorDesejado: number | null;
  localizacao: string | null;
  estadoConservacao: EstadoConservacao | null;
  historicoManutencao: HistoricoManutencao | null;
  historicoAcidentes: HistoricoAcidentes | null;
  quantidadeProprietarios: number | null;
  documentacao: Documentacao | null;
  observacoes: string | null;
  camposAutomaticos: string[];
  origens: Record<string, OrigemDado>;
  anuncioStatus: 'ATIVO' | 'REMOVIDO' | null;
  fipe: Fipe;
  fotos: Foto[];
  criadoEm: string;
  atualizadoEm: string;
};

/** Corpo de cadastro/edição (POST e PUT em /veiculos). */
export type VeiculoEntrada = {
  marca: string;
  modelo: string;
  versao: string | null;
  ano: number | null;
  cambio: Cambio | null;
  combustivel: Combustivel | null;
  quilometragem: number | null;
  cor: string;
  valorAnunciado: number | null;
  vendedor: string;
  linkAnuncio: string | null;
  valorDesejado: number | null;
  localizacao: string | null;
  estadoConservacao: EstadoConservacao | null;
  historicoManutencao: HistoricoManutencao | null;
  historicoAcidentes: HistoricoAcidentes | null;
  quantidadeProprietarios: number | null;
  documentacao: Documentacao | null;
  observacoes: string | null;
  camposAutomaticos: string[];
  fotosImportadas: string[];
};

export type Rascunho = {
  marca: string | null;
  modelo: string | null;
  versao: string | null;
  ano: number | null;
  cambio: Cambio | null;
  combustivel: Combustivel | null;
  quilometragem: number | null;
  cor: string | null;
  valorAnunciado: number | null;
  vendedor: string | null;
  linkAnuncio: string | null;
  localizacao: string | null;
};

export type ImportacaoResposta = {
  rascunho: Rascunho;
  camposAutomaticos: string[];
  fotos: { token: string; nomeOriginal: string }[];
  avisos: string[];
};

export type EventoHistorico = {
  id: string;
  veiculoId: string | null;
  veiculo: string;
  campo: string;
  valorAnterior: string | null;
  novoValor: string | null;
  origem: OrigemAlteracao;
  ocorridoEm: string;
};
