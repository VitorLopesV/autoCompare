import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { createMemoryRouter, RouterProvider } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import { AppProviders, routes } from '../../../App';
import { createQueryClient } from '../../../lib/queryClient';
import { propostaFalsa, registroFalso, veiculoFalso } from '../../../test/fixtures';
import { falha, mockApi, pagina } from '../../../test/mockApi';
import type { ResultadoComparacao } from './api';

function abrir() {
  const router = createMemoryRouter(routes, { initialEntries: ['/financeiro'] });
  render(
    <AppProviders client={createQueryClient()}>
      <RouterProvider router={router} />
    </AppProviders>,
  );
}

const simA = registroFalso();
const simB = registroFalso({ id: 'c3d4e5f6-0000-0000-0000-000000000003', valorEntrada: 30000 });
const prop = propostaFalsa();

const resultado: ResultadoComparacao = {
  itens: [
    {
      registroId: simA.id,
      tipo: 'SIMULACAO',
      veiculo: null,
      instituicao: null,
      valorVeiculo: { valor: 100000, origem: 'INFORMADO' },
      valorEntrada: { valor: 20000, origem: 'INFORMADO' },
      valorFinanciado: { valor: 80000, origem: 'CALCULADO' },
      taxaJurosMensal: { valor: 1.49, origem: 'INFORMADO' },
      quantidadeParcelas: { valor: 48, origem: 'INFORMADO' },
      valorParcela: { valor: 2344.99, origem: 'CALCULADO' },
      totalParcelas: { valor: 112559.52, origem: 'CALCULADO' },
      totalDesembolsado: { valor: 132559.52, origem: 'CALCULADO' },
      totalJuros: { valor: 32559.52, origem: 'CALCULADO' },
    },
    {
      registroId: prop.id,
      tipo: 'PROPOSTA',
      veiculo: { id: 'v1', nome: 'Honda Civic 2020' },
      instituicao: { id: 'i1', nome: 'Banco Alfa' },
      valorVeiculo: { valor: 100000, origem: 'INFORMADO' },
      valorEntrada: { valor: 15000, origem: 'INFORMADO' },
      valorFinanciado: { valor: 85000, origem: 'INFORMADO' },
      taxaJurosMensal: null, // proposta sem taxa informada
      quantidadeParcelas: { valor: 36, origem: 'INFORMADO' },
      valorParcela: { valor: 3100, origem: 'INFORMADO' },
      totalParcelas: { valor: 111600, origem: 'CALCULADO' },
      totalDesembolsado: { valor: 126600, origem: 'CALCULADO' },
      totalJuros: { valor: 26600, origem: 'CALCULADO' },
    },
  ],
  destaques: [
    { indicador: 'MENOR_PARCELA', registroIds: [simA.id] },
    { indicador: 'MENOR_ENTRADA', registroIds: [prop.id] },
    { indicador: 'MENOR_DESEMBOLSO_TOTAL', registroIds: [prop.id] },
    { indicador: 'MENOR_JUROS', registroIds: [prop.id] },
    { indicador: 'MENOR_PRAZO', registroIds: [prop.id] },
  ],
};

const base = {
  'GET /health': { status: 'ok', banco: 'ok' },
  'GET /instituicoes': [],
  'GET /veiculos': pagina([veiculoFalso()]),
  'GET /registros-financeiros': pagina([simA, simB, prop]),
};

async function selecionar(user: ReturnType<typeof userEvent.setup>, ...codigos: string[]) {
  for (const codigo of codigos) {
    await user.click(await screen.findByLabelText(`Selecionar ${codigo} para comparar`));
  }
}

describe('seleção para comparar', () => {
  it('só habilita "Comparar" com 2 ou mais registros, sem limite máximo', async () => {
    mockApi(base);
    const user = userEvent.setup();
    abrir();
    await screen.findByText('#A1B2C3D4');
    expect(
      screen.queryByRole('region', { name: 'Registros selecionados' }),
    ).not.toBeInTheDocument();

    await selecionar(user, '#A1B2C3D4');
    const barra = within(screen.getByRole('region', { name: 'Registros selecionados' }));
    expect(barra.getByText('1 registro selecionado')).toBeInTheDocument();
    expect(barra.getByRole('button', { name: 'Comparar' })).toBeDisabled();

    await selecionar(user, '#C3D4E5F6');
    expect(barra.getByRole('button', { name: 'Comparar' })).toBeEnabled();
    await selecionar(user, '#B2C3D4E5'); // um terceiro, e mais: sem limite
    expect(barra.getByText('3 registros selecionados')).toBeInTheDocument();
    expect(barra.getByRole('button', { name: 'Comparar' })).toBeEnabled();

    await user.click(barra.getByRole('button', { name: 'Limpar seleção' }));
    expect(
      screen.queryByRole('region', { name: 'Registros selecionados' }),
    ).not.toBeInTheDocument();
  });
});

describe('tabela comparativa', () => {
  it('mostra todos os indicadores, informado x calculado, ausentes e destaques sem vencedor geral', async () => {
    const api = mockApi({
      ...base,
      'POST /comparacoes-financeiras/calcular': resultado,
    });
    const user = userEvent.setup();
    abrir();
    await selecionar(user, '#A1B2C3D4', '#B2C3D4E5');
    await user.click(screen.getByRole('button', { name: 'Comparar' }));

    const modal = within(await screen.findByRole('dialog', { name: 'Comparação financeira' }));
    const tabela = within(await modal.findByRole('table'));
    expect(api.doTipo('POST', '/comparacoes-financeiras/calcular')[0].corpo).toEqual({
      registroIds: [simA.id, prop.id],
    });

    for (const indicador of [
      'Valor do veículo',
      'Entrada',
      'Valor financiado',
      'Taxa de juros mensal',
      'Quantidade de parcelas',
      'Valor da parcela',
      'Total das parcelas',
      'Total desembolsado',
      'Total de juros',
    ]) {
      expect(tabela.getByRole('rowheader', { name: indicador })).toBeInTheDocument();
    }

    // ausente: a proposta não informou a taxa
    const linhaTaxa = within(
      tabela.getByRole('rowheader', { name: 'Taxa de juros mensal' }).closest('tr')!,
    );
    expect(linhaTaxa.getByText('1,49%')).toBeInTheDocument();
    expect(linhaTaxa.getByText('Não informado')).toBeInTheDocument();

    // calculado (ƒx) x informado (sem selo)
    const linhaParcela = within(
      tabela.getByRole('rowheader', { name: 'Valor da parcela' }).closest('tr')!,
    );
    expect(linhaParcela.getByText('R$ 2.344,99').closest('.calc')).not.toBeNull();
    expect(linhaParcela.getByText('R$ 3.100,00').closest('.calc')).toBeNull();

    // destaques por indicador
    expect(
      within(linhaParcela.getByText('R$ 2.344,99').closest('td')!).getByText('Menor parcela'),
    ).toBeInTheDocument();
    const linhaEntrada = within(tabela.getByRole('rowheader', { name: 'Entrada' }).closest('tr')!);
    expect(
      within(linhaEntrada.getByText('R$ 15.000,00').closest('td')!).getByText('Menor entrada'),
    ).toBeInTheDocument();
    expect(tabela.getByText('Menor desembolso total')).toBeInTheDocument();
    expect(tabela.getByText('Menor valor de juros')).toBeInTheDocument();
    expect(tabela.getByText('Menor prazo')).toBeInTheDocument();

    // nenhum vencedor geral
    expect(modal.queryByText(/vencedor|melhor opção|recomendad/i)).toBeInTheDocument(); // só a frase "não há vencedor geral"
    expect(modal.queryAllByText(/vencedor/i)).toHaveLength(1);
  });

  it('mostra erro da comparação com nova tentativa', async () => {
    mockApi({
      ...base,
      'POST /comparacoes-financeiras/calcular': falha(400, {
        message: 'Selecione pelo menos 2 registros para comparar.',
      }),
    });
    const user = userEvent.setup();
    abrir();
    await selecionar(user, '#A1B2C3D4', '#B2C3D4E5');
    await user.click(screen.getByRole('button', { name: 'Comparar' }));
    expect(await screen.findByText('Não foi possível comparar os registros')).toBeInTheDocument();
  });
});

describe('comparações salvas', () => {
  it('salva com nome', async () => {
    const api = mockApi({
      ...base,
      'POST /comparacoes-financeiras/calcular': resultado,
      'POST /comparacoes-financeiras': {
        ...resultado,
        id: 'cf1',
        nome: 'Civic',
        criadoEm: '2026-11-25T12:00:00Z',
        quantidadeRegistros: 2,
      },
    });
    const user = userEvent.setup();
    abrir();
    await selecionar(user, '#A1B2C3D4', '#B2C3D4E5');
    await user.click(screen.getByRole('button', { name: 'Comparar' }));
    const modal = within(await screen.findByRole('dialog', { name: 'Comparação financeira' }));
    await modal.findByRole('table');

    await user.click(modal.getByRole('button', { name: 'Salvar comparação' }));
    expect(modal.getByText('Dê um nome para a comparação.')).toBeInTheDocument();
    expect(api.doTipo('POST', '/comparacoes-financeiras')).toHaveLength(0);

    await user.type(modal.getByLabelText('Nome da comparação'), 'Civic');
    await user.click(modal.getByRole('button', { name: 'Salvar comparação' }));
    await waitFor(() => expect(api.doTipo('POST', '/comparacoes-financeiras')).toHaveLength(1));
    expect(api.doTipo('POST', '/comparacoes-financeiras')[0].corpo).toEqual({
      nome: 'Civic',
      registroIds: [simA.id, prop.id],
    });
    expect(await modal.findByText('Comparação salva com os valores de agora.')).toBeInTheDocument();
  });

  it('lista e abre uma comparação salva com os valores do momento em que foi salva', async () => {
    mockApi({
      ...base,
      'GET /comparacoes-financeiras': [
        {
          id: 'cf1',
          nome: 'Civic: banco x simulação',
          criadoEm: '2026-11-25T15:00:00Z',
          quantidadeRegistros: 2,
        },
      ],
      'GET /comparacoes-financeiras/cf1': {
        ...resultado,
        id: 'cf1',
        nome: 'Civic: banco x simulação',
        criadoEm: '2026-11-25T15:00:00Z',
        quantidadeRegistros: 2,
      },
    });
    const user = userEvent.setup();
    abrir();
    await user.click(await screen.findByRole('button', { name: 'Comparações salvas' }));
    const modal = within(await screen.findByRole('dialog', { name: 'Comparações salvas' }));
    expect(await modal.findByText('Civic: banco x simulação')).toBeInTheDocument();
    expect(modal.getByText(/2 registros/)).toBeInTheDocument();

    await user.click(modal.getByRole('button', { name: 'Abrir Civic: banco x simulação' }));
    expect(await modal.findByText(/Valores do momento em que foi salva/)).toBeInTheDocument();
    expect(await modal.findByRole('table')).toBeInTheDocument();
    expect(modal.getByText('R$ 2.344,99')).toBeInTheDocument();
  });

  it('sem comparações salvas explica o próximo passo', async () => {
    mockApi({ ...base, 'GET /comparacoes-financeiras': [] });
    const user = userEvent.setup();
    abrir();
    await user.click(await screen.findByRole('button', { name: 'Comparações salvas' }));
    expect(await screen.findByText('Nenhuma comparação salva')).toBeInTheDocument();
  });
});
