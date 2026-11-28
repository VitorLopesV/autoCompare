import type { Registro } from '../pages/Financeiro/types';
import type { EventoHistorico, Veiculo } from '../pages/Veiculos/types';

export function veiculoFalso(parcial: Partial<Veiculo> = {}): Veiculo {
  return {
    id: 'v1',
    marca: 'Honda',
    modelo: 'Civic',
    versao: 'EXL 2.0',
    ano: 2020,
    cambio: 'AUTOMATICO',
    combustivel: 'FLEX',
    quilometragem: 48200,
    cor: 'Prata',
    valorAnunciado: 118900,
    vendedor: 'Loja Teste',
    estado: 'DISPONIVEL',
    linkAnuncio: null,
    valorDesejado: null,
    localizacao: null,
    estadoConservacao: null,
    historicoManutencao: null,
    historicoAcidentes: null,
    quantidadeProprietarios: null,
    documentacao: null,
    observacoes: null,
    camposAutomaticos: [],
    origens: {},
    anuncioStatus: null,
    fipe: {
      valor: null,
      mesReferencia: null,
      diferencaValor: null,
      diferencaPercentual: null,
      classificacao: 'INDISPONIVEL',
      atualizadoEm: null,
    },
    fotos: [],
    criadoEm: '2026-11-20T10:00:00Z',
    atualizadoEm: '2026-11-20T10:00:00Z',
    ...parcial,
  };
}

export function eventoFalso(parcial: Partial<EventoHistorico> = {}): EventoHistorico {
  return {
    id: 'e1',
    veiculoId: 'v1',
    veiculo: 'Honda Civic 2020',
    campo: 'Valor anunciado',
    valorAnterior: '118900.00',
    novoValor: '112500.00',
    origem: 'BOT',
    ocorridoEm: '2026-11-25T15:30:00Z',
    ...parcial,
  };
}

export function registroFalso(parcial: Partial<Registro> = {}): Registro {
  return {
    id: 'a1b2c3d4-0000-0000-0000-000000000001',
    tipo: 'SIMULACAO',
    instituicao: null,
    veiculo: null,
    valorVeiculo: 100000,
    valorEntrada: 20000,
    valorFinanciado: null,
    taxaJurosMensal: 1.49,
    quantidadeParcelas: 48,
    valorParcela: null,
    status: null,
    observacoes: null,
    calculado: {
      valorFinanciado: 80000,
      valorParcela: 2344.99,
      totalParcelas: 112559.52,
      totalDesembolsado: 132559.52,
      totalJuros: 32559.52,
    },
    criadoEm: '2026-11-20T10:00:00Z',
    atualizadoEm: '2026-11-20T10:00:00Z',
    ...parcial,
  };
}

export function propostaFalsa(parcial: Partial<Registro> = {}): Registro {
  return registroFalso({
    id: 'b2c3d4e5-0000-0000-0000-000000000002',
    tipo: 'PROPOSTA',
    instituicao: { id: 'i1', nome: 'Banco Alfa' },
    valorFinanciado: 85000,
    taxaJurosMensal: null,
    quantidadeParcelas: 36,
    valorParcela: 3100,
    valorEntrada: 15000,
    status: 'EM_ANALISE',
    calculado: {
      valorFinanciado: null,
      valorParcela: null,
      totalParcelas: 111600,
      totalDesembolsado: 126600,
      totalJuros: 26600,
    },
    ...parcial,
  });
}
