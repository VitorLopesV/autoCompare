import { formatCurrency, formatKm, formatNumber, formatPercent } from '../../lib/format';
import {
  ACIDENTES,
  CAMBIOS,
  COMBUSTIVEIS,
  CONSERVACOES,
  DOCUMENTACOES,
  MANUTENCOES,
  rotulo,
  type Opcao,
} from '../Veiculos/labels';

const LISTAS: Record<string, Opcao<string>[]> = {
  cambio: CAMBIOS,
  combustivel: COMBUSTIVEIS,
  estadoConservacao: CONSERVACOES,
  historicoManutencao: MANUTENCOES,
  historicoAcidentes: ACIDENTES,
  documentacao: DOCUMENTACOES,
};

/** Destaque → critério (linha) em que ele aparece. */
export const LINHA_DO_DESTAQUE: Record<string, string> = {
  MENOR_VALOR_ANUNCIADO: 'valorAnunciado',
  MENOR_QUILOMETRAGEM: 'quilometragem',
  ANO_MAIS_RECENTE: 'ano',
  MELHOR_ESTADO_CONSERVACAO: 'estadoConservacao',
  MANUTENCAO_MAIS_COMPLETA: 'historicoManutencao',
  SEM_ACIDENTES: 'historicoAcidentes',
};

/** Texto de um valor de critério; `null` = "Não informado". */
export function formatarValor(chave: string, valor: string | number | null): string | null {
  if (valor === null || valor === undefined || valor === '') return null;
  switch (chave) {
    case 'valorAnunciado':
    case 'valorDesejado':
    case 'fipeValor':
      return formatCurrency(Number(valor));
    case 'quilometragem':
      return formatKm(Number(valor));
    case 'fipeDiferencaPercentual':
      return formatPercent(Number(valor), 1);
    case 'quantidadeProprietarios':
      return formatNumber(Number(valor));
    default:
      return typeof valor === 'string' && LISTAS[chave]
        ? rotulo(LISTAS[chave], valor)
        : String(valor);
  }
}

const CLASSIFICACOES: Record<string, string> = {
  ABAIXO: 'Abaixo da FIPE',
  DENTRO: 'Dentro da faixa da FIPE',
  ACIMA: 'Acima da FIPE',
  MUITO_ACIMA: 'Muito acima da FIPE',
  BAIXA: 'Baixa',
  ADEQUADA: 'Adequada',
  ELEVADA: 'Elevada',
  MUITO_ELEVADA: 'Muito elevada',
};

/** Texto legível de um valor/classificação do ranking (enums viram rótulos). */
export function textoDoRanking(chave: string, valor: string | null): string | null {
  if (!valor) return null;
  const listas: Record<string, Opcao<string>[]> = {
    DOCUMENTACAO: DOCUMENTACOES,
    ESTADO_CONSERVACAO: CONSERVACOES,
    HISTORICO_ACIDENTES: ACIDENTES,
    HISTORICO_MANUTENCAO: MANUTENCOES,
  };
  const lista = listas[chave];
  if (lista) return rotulo(lista, valor);
  if (chave === 'PRECO_FIPE') return formatPercent(Number(valor), 1) ?? valor;
  if (chave === 'QUILOMETRAGEM') return formatKm(Number(valor)) ?? valor;
  if (chave === 'PROPRIETARIOS') return valor;
  return valor;
}

/** Faixa em que o critério caiu (ex.: "Acima da FIPE"); enums de lista já saem em `textoDoRanking`. */
export function textoDaClassificacao(chave: string, classificacao: string | null): string | null {
  if (!classificacao) return null;
  if (chave === 'PRECO_FIPE' || chave === 'QUILOMETRAGEM') {
    return CLASSIFICACOES[classificacao] ?? classificacao;
  }
  return null;
}

export function nota(n: number | null): string | null {
  return n === null ? null : formatNumber(n, 1);
}
