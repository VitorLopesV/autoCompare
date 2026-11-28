import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { createMemoryRouter, RouterProvider } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import { AppProviders, routes } from '../App';
import { createQueryClient } from '../lib/queryClient';
import { propostaFalsa, registroFalso, veiculoFalso } from '../test/fixtures';
import { falha, mockApi, pagina } from '../test/mockApi';

function abrir(caminho = '/financeiro') {
  const router = createMemoryRouter(routes, { initialEntries: [caminho] });
  render(
    <AppProviders client={createQueryClient()}>
      <RouterProvider router={router} />
    </AppProviders>,
  );
  return router;
}

const simulacao = registroFalso();
const proposta = propostaFalsa();
const banco = {
  id: 'i1',
  nome: 'Banco Alfa',
  tipo: 'Banco',
  observacoes: null,
  criadoEm: '',
  atualizadoEm: '',
};
const civic = veiculoFalso();

const base = {
  'GET /health': { status: 'ok', banco: 'ok' },
  'GET /instituicoes': [banco],
  'GET /veiculos': pagina([civic]),
};

async function linhaDe(codigo: string) {
  const celula = await screen.findByText(codigo);
  return within(celula.closest('tr') as HTMLElement);
}

describe('lista única do Financeiro', () => {
  it('mostra todas as colunas da seção 4.9', async () => {
    mockApi({ ...base, 'GET /registros-financeiros': pagina([simulacao, proposta]) });
    abrir();
    await screen.findByText('#A1B2C3D4');

    const colunas = screen.getAllByRole('columnheader').map((c) => c.textContent);
    expect(colunas).toEqual(
      expect.arrayContaining([
        'ID',
        'Tipo',
        'Instituição',
        'Veículo',
        'Valor do veículo',
        'Entrada',
        'Financiado',
        'Parcelas',
        'Valor da parcela',
        'Status',
        'Criado em',
      ]),
    );
    const sim = await linhaDe('#A1B2C3D4');
    expect(sim.getByText('Simulação')).toBeInTheDocument();
    expect(sim.getByText('R$ 100.000,00')).toBeInTheDocument();
    expect(sim.getByText('20/11/2026')).toBeInTheDocument();
    const prop = await linhaDe('#B2C3D4E5');
    expect(prop.getByText('Banco Alfa')).toBeInTheDocument();
  });

  it('simulação mostra financiado e parcela como calculados (ƒx); proposta mostra o informado', async () => {
    mockApi({ ...base, 'GET /registros-financeiros': pagina([simulacao, proposta]) });
    abrir();
    const sim = await linhaDe('#A1B2C3D4');
    expect(sim.getByText('R$ 80.000,00')).toBeInTheDocument();
    expect(sim.getByText('R$ 2.344,99')).toBeInTheDocument();
    expect(sim.getAllByRole('img', { name: 'Valor calculado' })).toHaveLength(2);

    const prop = await linhaDe('#B2C3D4E5');
    expect(prop.getByText('R$ 85.000,00')).toBeInTheDocument();
    expect(prop.getByText('R$ 3.100,00')).toBeInTheDocument();
    expect(prop.queryByRole('img', { name: 'Valor calculado' })).not.toBeInTheDocument();
  });

  it('status só aparece em propostas e é alterável na lista', async () => {
    const api = mockApi({
      ...base,
      'GET /registros-financeiros': pagina([simulacao, proposta]),
      'PATCH /registros-financeiros/:id/status': { ...proposta, status: 'APROVADA' },
    });
    const user = userEvent.setup();
    abrir();
    const sim = await linhaDe('#A1B2C3D4');
    expect(sim.queryByRole('combobox')).not.toBeInTheDocument(); // simulação: sem status

    await user.selectOptions(screen.getByLabelText('Status da proposta #B2C3D4E5'), 'APROVADA');
    await waitFor(() => expect(api.chamadas.some((c) => c.metodo === 'PATCH')).toBe(true));
    expect(api.chamadas.find((c) => c.metodo === 'PATCH')!.corpo).toEqual({ status: 'APROVADA' });
  });

  it('combina filtros por tipo, instituição, status e veículo e guarda no endereço', async () => {
    const api = mockApi({ ...base, 'GET /registros-financeiros': pagina([proposta]) });
    const user = userEvent.setup();
    const router = abrir();
    await screen.findByText('#B2C3D4E5');

    const filtros = within(screen.getByRole('search', { name: 'Filtros do Financeiro' }));
    await user.selectOptions(filtros.getByLabelText('Tipo'), 'PROPOSTA');
    await user.selectOptions(filtros.getByLabelText('Instituição'), 'i1');
    await user.selectOptions(filtros.getByLabelText('Status'), 'EM_ANALISE');
    await user.selectOptions(filtros.getByLabelText('Veículo'), 'v1');

    await waitFor(() => {
      const q = api.doTipo('GET', '/registros-financeiros').at(-1)!.query;
      expect(q.get('tipo')).toBe('PROPOSTA');
      expect(q.get('instituicaoId')).toBe('i1');
      expect(q.get('status')).toBe('EM_ANALISE');
      expect(q.get('veiculoId')).toBe('v1');
    });
    expect(router.state.location.search).toContain('tipo=PROPOSTA');
  });

  it('não manda ordem própria: a API entrega da mais recente para a mais antiga', async () => {
    const api = mockApi({ ...base, 'GET /registros-financeiros': pagina([simulacao]) });
    abrir();
    await screen.findByText('#A1B2C3D4');
    expect(api.doTipo('GET', '/registros-financeiros')[0].query.get('sort')).toBeNull();
  });

  it('estado vazio oferece simulação e proposta; erro oferece nova tentativa', async () => {
    mockApi({ ...base, 'GET /registros-financeiros': pagina([]) });
    abrir();
    expect(await screen.findByText('Simule um financiamento')).toBeInTheDocument();
  });

  it('mostra o erro de carregamento com "Tentar novamente"', async () => {
    mockApi({ ...base, 'GET /registros-financeiros': falha(500) });
    abrir();
    expect(
      await screen.findByText('Não foi possível carregar os registros', {}, { timeout: 4000 }),
    ).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Tentar novamente' })).toBeInTheDocument();
  });
});

describe('simulação própria', () => {
  it('exige os campos obrigatórios e mostra os resultados calculados depois de salvar', async () => {
    const api = mockApi({
      ...base,
      'GET /registros-financeiros': pagina([]),
      'POST /registros-financeiros': simulacao,
    });
    const user = userEvent.setup();
    abrir();
    await user.click((await screen.findAllByRole('button', { name: 'Nova simulação' }))[0]);
    const modal = within(await screen.findByRole('dialog', { name: 'Nova simulação' }));

    await user.click(modal.getByRole('button', { name: 'Calcular e salvar' }));
    expect(modal.getByText('Informe o valor do veículo.')).toBeInTheDocument();
    expect(modal.getByText('Informe o valor de entrada.')).toBeInTheDocument();
    expect(modal.getByText('Informe a taxa de juros mensal.')).toBeInTheDocument();
    expect(modal.getByText('Informe a quantidade de parcelas.')).toBeInTheDocument();
    expect(api.doTipo('POST', '/registros-financeiros')).toHaveLength(0);

    await user.type(modal.getByLabelText(/^Valor do veículo/), '100.000');
    await user.type(modal.getByLabelText(/^Valor de entrada/), '20000');
    await user.type(modal.getByLabelText(/^Taxa de juros mensal/), '1,49');
    await user.type(modal.getByLabelText(/^Quantidade de parcelas/), '48');
    await user.click(modal.getByRole('button', { name: 'Calcular e salvar' }));

    await waitFor(() => expect(api.doTipo('POST', '/registros-financeiros')).toHaveLength(1));
    expect(api.doTipo('POST', '/registros-financeiros')[0].corpo).toMatchObject({
      tipo: 'SIMULACAO',
      valorVeiculo: 100000,
      valorEntrada: 20000,
      taxaJurosMensal: 1.49,
      quantidadeParcelas: 48,
      valorFinanciado: null, // calculado pelo sistema, nunca enviado
      valorParcela: null,
      status: null, // simulação não tem status
      instituicaoId: null,
      veiculoId: null,
    });

    const resultados = within(await modal.findByRole('region', { name: 'Resultados calculados' }));
    expect(resultados.getByText('R$ 80.000,00')).toBeInTheDocument();
    expect(resultados.getByText('R$ 2.344,99')).toBeInTheDocument();
    expect(resultados.getByText('R$ 112.559,52')).toBeInTheDocument();
    expect(resultados.getByText('R$ 132.559,52')).toBeInTheDocument();
    expect(resultados.getByText('R$ 32.559,52')).toBeInTheDocument();
    expect(resultados.getAllByRole('img', { name: 'Valor calculado' })).toHaveLength(5);
  });

  it('simulação não pede status nem valor da parcela', async () => {
    mockApi({ ...base, 'GET /registros-financeiros': pagina([]) });
    const user = userEvent.setup();
    abrir();
    await user.click((await screen.findAllByRole('button', { name: 'Nova simulação' }))[0]);
    const modal = within(await screen.findByRole('dialog', { name: 'Nova simulação' }));
    expect(modal.queryByLabelText(/Status da proposta/)).not.toBeInTheDocument();
    expect(modal.queryByLabelText(/Valor da parcela/)).not.toBeInTheDocument();
    expect(modal.queryByLabelText(/Valor financiado/)).not.toBeInTheDocument();
  });
});

describe('proposta recebida', () => {
  it('exige instituição, financiado e parcela, e envia os valores exatamente como informados', async () => {
    const api = mockApi({
      ...base,
      'GET /registros-financeiros': pagina([]),
      'POST /registros-financeiros': proposta,
    });
    const user = userEvent.setup();
    abrir();
    await user.click((await screen.findAllByRole('button', { name: 'Registrar proposta' }))[0]);
    const modal = within(await screen.findByRole('dialog', { name: 'Nova proposta recebida' }));

    await user.click(modal.getByRole('button', { name: 'Cadastrar proposta' }));
    expect(modal.getByText('Informe a instituição financeira.')).toBeInTheDocument();
    expect(modal.getByText('Informe o valor financiado.')).toBeInTheDocument();
    expect(modal.getByText('Informe o valor da parcela.')).toBeInTheDocument();
    expect(api.doTipo('POST', '/registros-financeiros')).toHaveLength(0);

    await user.selectOptions(await modal.findByLabelText(/^Instituição financeira/), 'i1');
    await user.type(modal.getByLabelText(/^Valor do veículo/), '100000');
    await user.type(modal.getByLabelText(/^Valor de entrada/), '15000');
    await user.type(modal.getByLabelText(/^Valor financiado/), '85000');
    await user.type(modal.getByLabelText(/^Quantidade de parcelas/), '36');
    await user.type(modal.getByLabelText(/^Valor da parcela/), '3.100,00');
    await user.selectOptions(modal.getByLabelText(/Status da proposta/), 'APROVADA');
    await user.click(modal.getByRole('button', { name: 'Cadastrar proposta' }));

    await waitFor(() => expect(api.doTipo('POST', '/registros-financeiros')).toHaveLength(1));
    expect(api.doTipo('POST', '/registros-financeiros')[0].corpo).toMatchObject({
      tipo: 'PROPOSTA',
      instituicaoId: 'i1',
      valorFinanciado: 85000,
      valorParcela: 3100,
      taxaJurosMensal: null,
      quantidadeParcelas: 36,
      status: 'APROVADA',
    });
  });

  it('edita um registro existente com os valores preenchidos', async () => {
    const api = mockApi({
      ...base,
      'GET /registros-financeiros': pagina([proposta]),
      'PUT /registros-financeiros/:id': proposta,
    });
    const user = userEvent.setup();
    abrir();
    const linha = await linhaDe('#B2C3D4E5');
    await user.click(linha.getByRole('button', { name: 'Editar #B2C3D4E5' }));

    const modal = within(await screen.findByRole('dialog', { name: 'Editar proposta recebida' }));
    expect(modal.getByLabelText(/^Valor financiado/)).toHaveValue('85000');
    expect(modal.getByLabelText(/^Valor da parcela/)).toHaveValue('3100');
    await user.clear(modal.getByLabelText(/^Valor da parcela/));
    await user.type(modal.getByLabelText(/^Valor da parcela/), '3200');
    await user.click(modal.getByRole('button', { name: 'Salvar alterações' }));

    await waitFor(() =>
      expect(api.doTipo('PUT', `/registros-financeiros/${proposta.id}`)).toHaveLength(1),
    );
    expect(api.doTipo('PUT', `/registros-financeiros/${proposta.id}`)[0].corpo).toMatchObject({
      valorParcela: 3200,
      valorFinanciado: 85000,
    });
  });
});

describe('ações do registro', () => {
  it('duplica um registro', async () => {
    const api = mockApi({
      ...base,
      'GET /registros-financeiros': pagina([simulacao]),
      'POST /registros-financeiros/:id/duplicar': { ...simulacao, id: 'c3d4e5f6-0000' },
    });
    const user = userEvent.setup();
    abrir();
    await user.click(
      (await linhaDe('#A1B2C3D4')).getByRole('button', { name: 'Duplicar #A1B2C3D4' }),
    );
    await waitFor(() =>
      expect(api.doTipo('POST', `/registros-financeiros/${simulacao.id}/duplicar`)).toHaveLength(1),
    );
  });

  it('só exclui depois da confirmação', async () => {
    const api = mockApi({
      ...base,
      'GET /registros-financeiros': pagina([simulacao]),
      'DELETE /registros-financeiros/:id': undefined,
    });
    const user = userEvent.setup();
    abrir();
    await user.click(
      (await linhaDe('#A1B2C3D4')).getByRole('button', { name: 'Excluir #A1B2C3D4' }),
    );

    const confirmacao = within(await screen.findByRole('dialog', { name: 'Excluir #A1B2C3D4?' }));
    await user.click(confirmacao.getByRole('button', { name: 'Cancelar' }));
    expect(api.doTipo('DELETE', `/registros-financeiros/${simulacao.id}`)).toHaveLength(0);

    await user.click(
      (await linhaDe('#A1B2C3D4')).getByRole('button', { name: 'Excluir #A1B2C3D4' }),
    );
    await user.click(
      within(await screen.findByRole('dialog', { name: 'Excluir #A1B2C3D4?' })).getByRole(
        'button',
        {
          name: 'Excluir',
        },
      ),
    );
    await waitFor(() =>
      expect(api.doTipo('DELETE', `/registros-financeiros/${simulacao.id}`)).toHaveLength(1),
    );
  });

  it('associa, troca e remove o veículo do registro', async () => {
    const outro = veiculoFalso({
      id: 'v9',
      marca: 'Fiat',
      modelo: 'Argo',
      versao: null,
      ano: 2022,
    });
    const api = mockApi({
      ...base,
      'GET /veiculos': pagina([civic, outro]),
      'GET /registros-financeiros': pagina([
        simulacao,
        propostaFalsa({ veiculo: { id: 'v1', nome: 'Honda Civic 2020' } }),
      ]),
      'PUT /registros-financeiros/:id/veiculo': simulacao,
    });
    const user = userEvent.setup();
    abrir();

    // Associar (registro sem veículo)
    await user.click(
      (await linhaDe('#A1B2C3D4')).getByRole('button', { name: 'Associar veículo' }),
    );
    let modal = within(await screen.findByRole('dialog', { name: 'Veículo relacionado' }));
    await user.selectOptions(await modal.findByLabelText('Veículo'), 'v9');
    await user.click(modal.getByRole('button', { name: 'Associar veículo' }));
    await waitFor(() => expect(api.chamadas.filter((c) => c.metodo === 'PUT')).toHaveLength(1));
    expect(api.chamadas.filter((c) => c.metodo === 'PUT')[0].corpo).toEqual({ veiculoId: 'v9' });

    // Trocar / remover (registro com veículo)
    await user.click(
      (await linhaDe('#B2C3D4E5')).getByRole('button', { name: 'Honda Civic 2020' }),
    );
    modal = within(await screen.findByRole('dialog', { name: 'Veículo relacionado' }));
    await user.click(modal.getByRole('button', { name: 'Remover vínculo' }));
    await waitFor(() => expect(api.chamadas.filter((c) => c.metodo === 'PUT')).toHaveLength(2));
    expect(api.chamadas.filter((c) => c.metodo === 'PUT')[1].corpo).toEqual({ veiculoId: null });
  });
});

describe('instituições financeiras', () => {
  it('lista, cadastra e edita', async () => {
    const api = mockApi({
      ...base,
      'GET /registros-financeiros': pagina([]),
      'POST /instituicoes': { ...banco, id: 'i2', nome: 'Cooperativa Beta' },
      'PUT /instituicoes/:id': banco,
    });
    const user = userEvent.setup();
    abrir();
    await user.click(await screen.findByRole('button', { name: 'Instituições' }));
    const modal = within(await screen.findByRole('dialog', { name: 'Instituições financeiras' }));
    expect(await modal.findByText('Banco Alfa')).toBeInTheDocument();

    await user.click(modal.getByRole('button', { name: 'Nova instituição' }));
    await user.click(modal.getByRole('button', { name: 'Cadastrar instituição' }));
    expect(modal.getByText('Informe o nome da instituição.')).toBeInTheDocument();
    await user.type(modal.getByLabelText(/^Nome/), 'Cooperativa Beta');
    await user.type(modal.getByLabelText(/^Tipo/), 'Cooperativa');
    await user.click(modal.getByRole('button', { name: 'Cadastrar instituição' }));
    await waitFor(() => expect(api.doTipo('POST', '/instituicoes')).toHaveLength(1));
    expect(api.doTipo('POST', '/instituicoes')[0].corpo).toEqual({
      nome: 'Cooperativa Beta',
      tipo: 'Cooperativa',
      observacoes: null,
    });

    await user.click(await modal.findByRole('button', { name: 'Editar Banco Alfa' }));
    const campo = modal.getByLabelText(/^Nome/);
    expect(campo).toHaveValue('Banco Alfa');
    await user.clear(campo);
    await user.type(campo, 'Banco Alfa S.A.');
    await user.click(modal.getByRole('button', { name: 'Salvar alterações' }));
    await waitFor(() => expect(api.doTipo('PUT', '/instituicoes/i1')).toHaveLength(1));
    expect((api.doTipo('PUT', '/instituicoes/i1')[0].corpo as { nome: string }).nome).toBe(
      'Banco Alfa S.A.',
    );
  });
});
