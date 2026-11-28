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
