import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { createMemoryRouter, RouterProvider } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import { AppProviders, routes } from '../../App';
import { createQueryClient } from '../../lib/queryClient';
import { veiculoFalso } from '../../test/fixtures';
import { mockApi, pagina } from '../../test/mockApi';
import type { ResultadoDestaques, ResultadoPontuacao } from './api';

function abrir(url = '/comparador') {
  const router = createMemoryRouter(routes, { initialEntries: [url] });
  render(
    <AppProviders client={createQueryClient()}>
      <RouterProvider router={router} />
    </AppProviders>,
  );
  return router;
}

const civic = veiculoFalso({ id: 'a1', marca: 'Honda', modelo: 'Civic' });
const corolla = veiculoFalso({ id: 'b2', marca: 'Toyota', modelo: 'Corolla', ano: 2021 });
const gol = veiculoFalso({ id: 'c3', marca: 'VW', modelo: 'Gol', estado: 'VENDIDO_INDISPONIVEL' });
const fusca = veiculoFalso({ id: 'd4', marca: 'VW', modelo: 'Fusca', estado: 'EM_NEGOCIACAO' });

const destaques: ResultadoDestaques = {
  veiculos: [
    { id: 'a1', descricao: 'Honda Civic 2020' },
    { id: 'b2', descricao: 'Toyota Corolla 2021' },
  ],
  categorias: [
    {
      nome: 'Preço',
      criterios: [
        {
          chave: 'valorAnunciado',
          rotulo: 'Valor anunciado',
          valores: [
            { veiculoId: 'a1', valor: 100000 },
            { veiculoId: 'b2', valor: 90000 },
          ],
        },
        {
          chave: 'valorDesejado',
          rotulo: 'Valor desejado',
          valores: [
            { veiculoId: 'a1', valor: null },
            { veiculoId: 'b2', valor: 85000 },
          ],
        },
      ],
    },
    {
      nome: 'Conservação',
      criterios: [
        {
          chave: 'estadoConservacao',
          rotulo: 'Estado de conservação',
          valores: [
            { veiculoId: 'a1', valor: 'BOM' },
            { veiculoId: 'b2', valor: 'EXCELENTE' },
          ],
        },
      ],
    },
  ],
  destaques: [
    { chave: 'MENOR_VALOR_ANUNCIADO', rotulo: 'Menor preço anunciado', veiculoIds: ['b2'] },
  ],
};

const criterios = (avaliado: boolean) => [
  {
    chave: 'DOCUMENTACAO',
    rotulo: 'Documentação',
    avaliado,
    valor: avaliado ? 'REGULAR' : null,
    classificacao: avaliado ? 'REGULAR' : null,
    pontos: avaliado ? 100 : null,
    pesoEfetivo: avaliado ? 50 : null,
    contribuicao: avaliado ? 50 : null,
  },
  {
    chave: 'ESTADO_CONSERVACAO',
    rotulo: 'Estado de conservação',
    avaliado: false,
    valor: null,
    classificacao: null,
    pontos: null,
    pesoEfetivo: null,
    contribuicao: null,
  },
];

const pontuacao: ResultadoPontuacao = {
  modo: 'PADRAO',
  pesos: {
    DOCUMENTACAO: 20,
    ESTADO_CONSERVACAO: 20,
    HISTORICO_ACIDENTES: 15,
    HISTORICO_MANUTENCAO: 15,
    PROPRIETARIOS: 10,
    PRECO_FIPE: 10,
    QUILOMETRAGEM: 5,
    ANO: 5,
  },
  ranking: [
    {
      veiculoId: 'a1',
      descricao: 'Honda Civic 2020',
      posicao: 1,
      nota: 80,
      criterios: criterios(true),
      naoInformados: ['ESTADO_CONSERVACAO'],
    },
    {
      veiculoId: 'b2',
      descricao: 'Toyota Corolla 2021',
      posicao: 1,
      nota: 80,
      criterios: criterios(true),
      naoInformados: [],
    },
    {
      veiculoId: 'd4',
      descricao: 'VW Fusca 1970',
      posicao: null,
      nota: null,
      criterios: criterios(false),
      naoInformados: ['DOCUMENTACAO', 'ESTADO_CONSERVACAO'],
    },
  ],
};

const base = {
  'GET /health': { status: 'ok', banco: 'ok' },
  'GET /veiculos': pagina([civic, corolla, gol, fusca]),
};

describe('seleção de veículos', () => {
  it('mostra por padrão só Disponível e Em negociação; os demais aparecem com o filtro', async () => {
    mockApi(base);
    const user = userEvent.setup();
    abrir();
    expect(await screen.findByLabelText(/Selecionar Honda Civic/)).toBeInTheDocument();
    expect(screen.getByLabelText(/Selecionar VW Fusca/)).toBeInTheDocument();
    expect(screen.queryByLabelText(/Selecionar VW Gol/)).not.toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Vendido/Indisponível' }));
    expect(screen.getByLabelText(/Selecionar VW Gol/)).toBeInTheDocument();
  });

  it('guarda a seleção na URL, sem duplicar, permite remover e só compara com 2 ou mais', async () => {
    mockApi(base);
    const user = userEvent.setup();
    const router = abrir('/comparador?veiculos=a1,a1');
    await screen.findByLabelText(/Selecionar Honda Civic/);
    const barra = within(screen.getByRole('region', { name: 'Veículos selecionados' }));
    expect(barra.getByText('1 veículo selecionado')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Comparar' })).toBeDisabled();

    await user.click(screen.getByLabelText(/Selecionar Toyota Corolla/));
    expect(barra.getByText('2 veículos selecionados')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Comparar' })).toBeEnabled();
    expect(router.state.location.search).toBe('?veiculos=a1%2Cb2');

    await user.click(screen.getByLabelText(/Selecionar Toyota Corolla/));
    expect(barra.getByText('1 veículo selecionado')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Comparar' })).toBeDisabled();
  });
});

describe('comparação por destaques', () => {
  it('mostra valores, Não informado, destaque do melhor e permite ocultar categorias', async () => {
    const api = mockApi({ ...base, 'POST /comparador/destaques': destaques });
    const user = userEvent.setup();
    abrir('/comparador?veiculos=a1,b2');
    await user.click(await screen.findByRole('button', { name: 'Comparar' }));

    const tabela = within(await screen.findByRole('table', { name: 'Comparação de veículos' }));
    expect(api.doTipo('POST', '/comparador/destaques')[0].corpo).toEqual({
      veiculoIds: ['a1', 'b2'],
    });
    expect(tabela.getByText('R$ 90.000,00')).toBeInTheDocument();
    const linhaDesejado = within(
      tabela.getByRole('rowheader', { name: 'Valor desejado' }).closest('tr')!,
    );
    expect(linhaDesejado.getByText('Não informado')).toBeInTheDocument();
    expect(linhaDesejado.getByText('R$ 85.000,00')).toBeInTheDocument();
    expect(tabela.getByText('Excelente')).toBeInTheDocument();

    const melhor = tabela.getByText('R$ 90.000,00').closest('td')!;
    expect(within(melhor).getByText('Menor preço anunciado')).toBeInTheDocument();
    expect(melhor).toHaveClass('best');

    await user.click(screen.getByRole('button', { name: 'Conservação' }));
    expect(tabela.queryByText('Estado de conservação')).not.toBeInTheDocument();
    expect(tabela.getByText('Valor anunciado')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Conservação' }));
    expect(tabela.getByText('Estado de conservação')).toBeInTheDocument();
  });
});

describe('comparação por pontuação', () => {
  it('modo padrão mostra pesos, ranking com empate, contribuição e critérios sem dado', async () => {
    const api = mockApi({ ...base, 'POST /comparador/pontuacao': pontuacao });
    const user = userEvent.setup();
    abrir('/comparador?veiculos=a1,b2');
    await user.click(await screen.findByRole('button', { name: 'Pontuação' }));
    const pesosPadrao = within(screen.getByRole('list', { name: 'Pesos padrão' }));
    expect(pesosPadrao.getByText('Documentação')).toBeInTheDocument();
    expect(pesosPadrao.getAllByText('20%')).toHaveLength(2);

    await user.click(screen.getByRole('button', { name: 'Comparar' }));
    const ranking = within(await screen.findByRole('list', { name: 'Ranking' }));
    expect(api.doTipo('POST', '/comparador/pontuacao')[0].corpo).toEqual({
      veiculoIds: ['a1', 'b2'],
      modo: 'PADRAO',
    });
    // empate: os dois com 1º e selo de empate
    expect(ranking.getAllByText('1º')).toHaveLength(2);
    expect(ranking.getAllByText('Empate')).toHaveLength(2);
    expect(ranking.getAllByText('80,0 pts').length).toBe(2);
    // contribuição por critério e critério sem dado fora da nota
    expect(ranking.getAllByText('50,0').length).toBeGreaterThan(0);
    expect(ranking.getAllByText(/Não informado — fora da nota/).length).toBeGreaterThan(0);
    // veículo sem nota
    expect(ranking.getByText('Sem nota')).toBeInTheDocument();
    expect(ranking.getByText(/Nenhum critério pôde ser avaliado/)).toBeInTheDocument();
  });

  it('modo personalizado envia os pesos e mostra os normalizados', async () => {
    const api = mockApi({
      ...base,
      'POST /comparador/pontuacao': {
        ...pontuacao,
        modo: 'PERSONALIZADO',
        pesos: {
          ...pontuacao.pesos,
          DOCUMENTACAO: 50,
          ESTADO_CONSERVACAO: 50,
          HISTORICO_ACIDENTES: 0,
        },
      },
    });
    const user = userEvent.setup();
    abrir('/comparador?veiculos=a1,b2');
    await user.click(await screen.findByRole('button', { name: 'Pontuação' }));
    await user.click(screen.getByRole('button', { name: 'Pesos personalizados' }));

    const doc = screen.getByLabelText('Documentação');
    await user.clear(doc);
    await user.type(doc, '50');
    await user.click(screen.getByRole('button', { name: 'Comparar' }));

    await screen.findByRole('list', { name: 'Ranking' });
    const enviado = api.doTipo('POST', '/comparador/pontuacao')[0].corpo as {
      modo: string;
      pesos: Record<string, number>;
    };
    expect(enviado.modo).toBe('PERSONALIZADO');
    expect(enviado.pesos.DOCUMENTACAO).toBe(50);
    expect(enviado.pesos.ANO).toBe(5);
    expect(screen.getByText(/Pesos personalizados \(normalizados\)/)).toBeInTheDocument();
    expect(screen.getAllByText(/ajustados para somar 100%/).length).toBeGreaterThan(0);
  });

  it('recusa pesos todos zerados sem chamar a API', async () => {
    const api = mockApi({ ...base, 'POST /comparador/pontuacao': pontuacao });
    const user = userEvent.setup();
    abrir('/comparador?veiculos=a1,b2');
    await user.click(await screen.findByRole('button', { name: 'Pontuação' }));
    await user.click(screen.getByRole('button', { name: 'Pesos personalizados' }));
    for (const campo of screen
      .getAllByRole('textbox')
      .filter((c) => (c as HTMLInputElement).inputMode === 'decimal')) {
      await user.clear(campo);
      await user.type(campo, '0');
    }
    await user.click(screen.getByRole('button', { name: 'Comparar' }));
    expect(await screen.findByText(/pelo menos um maior que zero/)).toBeInTheDocument();
    expect(api.doTipo('POST', '/comparador/pontuacao')).toHaveLength(0);
  });
});

describe('comparações salvas', () => {
  it('salva com nome, lista, abre (snapshot) e exclui sem apagar veículos', async () => {
    let lista = [
      {
        id: 'cv1',
        nome: 'Sedãs',
        tipo: 'DESTAQUES',
        criadoEm: '2026-11-25T15:00:00Z',
        quantidadeVeiculos: 2,
      },
    ];
    const api = mockApi({
      ...base,
      'POST /comparador/destaques': destaques,
      'POST /comparacoes-veiculos': () => ({
        id: 'cv2',
        nome: 'Minha',
        tipo: 'DESTAQUES',
        criadoEm: '2026-11-26T10:00:00Z',
        veiculoIds: ['a1', 'b2'],
        pesos: null,
        resultado: destaques,
      }),
      'GET /comparacoes-veiculos': () => lista,
      'GET /comparacoes-veiculos/cv1': {
        id: 'cv1',
        nome: 'Sedãs',
        tipo: 'DESTAQUES',
        criadoEm: '2026-11-25T15:00:00Z',
        veiculoIds: ['a1', 'b2'],
        pesos: null,
        resultado: destaques,
      },
      'DELETE /comparacoes-veiculos/cv1': () => {
        lista = [];
        return undefined;
      },
    });
    const user = userEvent.setup();
    abrir('/comparador?veiculos=a1,b2');
    await user.click(await screen.findByRole('button', { name: 'Comparar' }));
    await screen.findByRole('table', { name: 'Comparação de veículos' });

    const salvar = within(screen.getByRole('region', { name: 'Salvar comparação' }));
    await user.click(salvar.getByRole('button', { name: 'Salvar comparação' }));
    expect(salvar.getByText('Dê um nome para a comparação.')).toBeInTheDocument();
    await user.type(salvar.getByLabelText('Nome da comparação'), 'Minha');
    await user.click(salvar.getByRole('button', { name: 'Salvar comparação' }));
    await waitFor(() => expect(api.doTipo('POST', '/comparacoes-veiculos')).toHaveLength(1));
    expect(api.doTipo('POST', '/comparacoes-veiculos')[0].corpo).toEqual({
      nome: 'Minha',
      tipo: 'DESTAQUES',
      veiculoIds: ['a1', 'b2'],
    });

    await user.click(screen.getByRole('button', { name: 'Comparações salvas' }));
    const modal = within(await screen.findByRole('dialog', { name: 'Comparações salvas' }));
    expect(await modal.findByText('Sedãs')).toBeInTheDocument();
    expect(modal.getByText('Destaques')).toBeInTheDocument();
    expect(modal.getByText(/2 veículos/)).toBeInTheDocument();

    await user.click(modal.getByRole('button', { name: 'Abrir Sedãs' }));
    expect(await modal.findByText(/Valores do momento em que foi salva/)).toBeInTheDocument();
    expect(await modal.findByRole('table')).toBeInTheDocument();
    await user.click(modal.getByRole('button', { name: /Voltar à lista/ }));

    await user.click(await modal.findByRole('button', { name: 'Excluir Sedãs' }));
    const confirmar = within(await screen.findByRole('dialog', { name: 'Excluir comparação?' }));
    await user.click(confirmar.getByRole('button', { name: 'Excluir' }));
    await waitFor(() => expect(api.doTipo('DELETE', '/comparacoes-veiculos/cv1')).toHaveLength(1));
    expect(api.doTipo('DELETE', '/veiculos/a1')).toHaveLength(0);
    expect(await screen.findByText('Nenhuma comparação salva')).toBeInTheDocument();
  });
});
