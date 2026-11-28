import type {
  Cambio,
  Combustivel,
  Documentacao,
  EstadoConservacao,
  HistoricoAcidentes,
  HistoricoManutencao,
  Veiculo,
} from './types';

export type Opcao<T extends string> = { value: T; label: string };

export const CAMBIOS: Opcao<Cambio>[] = [
  { value: 'MANUAL', label: 'Manual' },
  { value: 'AUTOMATICO', label: 'Automático' },
  { value: 'CVT', label: 'CVT' },
  { value: 'AUTOMATIZADO', label: 'Automatizado' },
];

export const COMBUSTIVEIS: Opcao<Combustivel>[] = [
  { value: 'GASOLINA', label: 'Gasolina' },
  { value: 'ETANOL', label: 'Etanol' },
  { value: 'FLEX', label: 'Flex' },
  { value: 'DIESEL', label: 'Diesel' },
  { value: 'ELETRICO', label: 'Elétrico' },
  { value: 'HIBRIDO', label: 'Híbrido' },
  { value: 'GNV', label: 'GNV' },
];

export const CONSERVACOES: Opcao<EstadoConservacao>[] = [
  { value: 'EXCELENTE', label: 'Excelente' },
  { value: 'BOM', label: 'Bom' },
  { value: 'REGULAR', label: 'Regular' },
  { value: 'RUIM', label: 'Ruim' },
];

export const MANUTENCOES: Opcao<HistoricoManutencao>[] = [
  { value: 'COMPLETO', label: 'Completo' },
  { value: 'BOM', label: 'Bom' },
  { value: 'PARCIAL', label: 'Parcial' },
  { value: 'SEM_HISTORICO', label: 'Sem histórico' },
];

export const ACIDENTES: Opcao<HistoricoAcidentes>[] = [
  { value: 'SEM_ACIDENTES', label: 'Sem acidentes registrados' },
  { value: 'LEVES', label: 'Acidentes leves' },
  { value: 'MODERADOS', label: 'Acidentes moderados' },
  { value: 'GRAVES', label: 'Acidentes graves' },
];

export const DOCUMENTACOES: Opcao<Documentacao>[] = [
  { value: 'REGULAR', label: 'Regular' },
  { value: 'COM_PENDENCIAS', label: 'Com pendências' },
  { value: 'IRREGULAR', label: 'Irregular' },
];

/** Rótulo de um valor de lista; `null` quando o dado não foi informado. */
export function rotulo<T extends string>(
  opcoes: Opcao<T>[],
  valor: T | null | undefined,
): string | null {
  if (!valor) return null;
  return opcoes.find((o) => o.value === valor)?.label ?? valor;
}

/** "Honda Civic EXL 2.0 2020" */
export function descricaoVeiculo(v: Pick<Veiculo, 'marca' | 'modelo' | 'versao' | 'ano'>) {
  return [v.marca, v.modelo, v.versao, v.ano].filter(Boolean).join(' ');
}

/** Campos obrigatórios do cadastro e a mensagem de cada um. */
export const OBRIGATORIOS = {
  marca: 'Informe a marca.',
  modelo: 'Informe o modelo.',
  ano: 'Informe o ano.',
  cambio: 'Informe o câmbio.',
  combustivel: 'Informe o combustível.',
  quilometragem: 'Informe a quilometragem.',
  cor: 'Informe a cor.',
  valorAnunciado: 'Informe o valor anunciado.',
  vendedor: 'Informe o nome do vendedor ou da empresa.',
} as const;
