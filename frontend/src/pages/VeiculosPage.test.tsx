import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { createMemoryRouter, RouterProvider } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import { AppProviders, routes } from '../App';
import { createQueryClient } from '../lib/queryClient';
import { eventoFalso, veiculoFalso } from '../test/fixtures';
import { falha, mockApi, pagina } from '../test/mockApi';

function abrir(caminho = '/veiculos') {
  const router = createMemoryRouter(routes, { initialEntries: [caminho] });
  render(
    <AppProviders client={createQueryClient()}>
      <RouterProvider router={router} />
    </AppProviders>,
  );
  return router;
}

const civic = veiculoFalso();
const corolla = veiculoFalso({
  id: 'v2',
  marca: 'Toyota',
  modelo: 'Corolla',
  versao: null,
  ano: 2018,
  valorAnunciado: 99000,
  quilometragem: 80000,
  estado: 'EM_NEGOCIACAO',
});

const base = {
  'GET /health': { status: 'ok', banco: 'ok' },
  'GET /historico': pagina([]),
};

describe('listagem de veículos', () => {
  it('alterna entre cards e tabela e guarda o modo no endereço', async () => {
    mockApi({ ...base, 'GET /veiculos': pagina([civic, corolla]) });
    const user = userEvent.setup();
    const router = abrir();

    expect(await screen.findByRole('heading', { name: /Honda Civic 2020/ })).toBeInTheDocument();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Tabela' }));
    expect(await screen.findByRole('table')).toBeInTheDocument();
    expect(router.state.location.search).toContain('modo=tabela');

    await user.click(screen.getByRole('button', { name: 'Cards' }));
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
    expect(router.state.location.search).not.toContain('modo');
  });

  it('abre direto na tabela quando o endereço pede', async () => {
    mockApi({ ...base, 'GET /veiculos': pagina([civic]) });
    abrir('/veiculos?modo=tabela');
    expect(await screen.findByRole('table')).toBeInTheDocument();
  });

  it('combina filtros, manda para a API e guarda no endereço', async () => {
    const api = mockApi({ ...base, 'GET /veiculos': pagina([civic]) });
    const user = userEvent.setup();
    const router = abrir();
    await screen.findByRole('heading', { name: /Honda Civic/ });

    await user.click(screen.getByRole('button', { name: 'Disponível' }));
    await user.type(screen.getByLabelText('Marca'), 'Honda');
    await user.type(screen.getByLabelText('Preço até'), '120000');

    await waitFor(() => {
      const ultima = api.doTipo('GET', '/veiculos').at(-1)!;
      expect(ultima.query.getAll('estado')).toEqual(['DISPONIVEL']);
      expect(ultima.query.get('marca')).toBe('Honda');
      expect(ultima.query.get('precoMax')).toBe('120000');
    });
    expect(router.state.location.search).toContain('estado=DISPONIVEL');

    await user.click(screen.getByRole('button', { name: 'Limpar filtros' }));
    await waitFor(() => expect(router.state.location.search).toBe(''));
  });

  it('ordena pela tabela e pelo seletor', async () => {
    const api = mockApi({ ...base, 'GET /veiculos': pagina([civic, corolla]) });
    const user = userEvent.setup();
    abrir('/veiculos?modo=tabela');
    await screen.findByRole('table');

    await user.click(screen.getByRole('button', { name: 'Preço' }));
    await waitFor(() =>
      expect(api.doTipo('GET', '/veiculos').at(-1)!.query.get('sort')).toBe('valorAnunciado,asc'),
    );
    await user.click(screen.getByRole('button', { name: 'Preço' }));
    await waitFor(() =>
      expect(api.doTipo('GET', '/veiculos').at(-1)!.query.get('sort')).toBe('valorAnunciado,desc'),
    );
    await user.selectOptions(screen.getByLabelText('Ordenar por'), 'ano,desc');
    await waitFor(() =>
      expect(api.doTipo('GET', '/veiculos').at(-1)!.query.get('sort')).toBe('ano,desc'),
    );
  });

  it('troca o estado direto na listagem e recarrega a lista e o histórico', async () => {
    const api = mockApi({
      ...base,
      'GET /veiculos': pagina([civic]),
      'PATCH /veiculos/:id/estado': { ...civic, estado: 'EM_NEGOCIACAO' },
    });
    const user = userEvent.setup();
    abrir();
    const seletor = await screen.findByLabelText('Estado de Honda Civic EXL 2.0 2020');
    const historicoAntes = api.doTipo('GET', '/historico').length;

    await user.selectOptions(seletor, 'EM_NEGOCIACAO');

    await waitFor(() => expect(api.doTipo('PATCH', '/veiculos/v1/estado')).toHaveLength(1));
    expect(api.doTipo('PATCH', '/veiculos/v1/estado')[0].corpo).toEqual({
      estado: 'EM_NEGOCIACAO',
    });
    await waitFor(() =>
      expect(api.doTipo('GET', '/historico').length).toBeGreaterThan(historicoAntes),
    );
  });

  it('mostra erro com nova tentativa e o vazio com próximo passo', async () => {
    mockApi({ ...base, 'GET /veiculos': falha(500) });
    abrir();
    expect(
      await screen.findByText('Não foi possível carregar os veículos', {}, { timeout: 4000 }),
    ).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Tentar novamente' })).toBeInTheDocument();
  });

  it('sem veículos oferece cadastro manual e importação', async () => {
    mockApi({ ...base, 'GET /veiculos': pagina([]) });
    abrir();
    expect(await screen.findByText('Nenhum veículo por aqui ainda')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Cadastro manual' })).toBeInTheDocument();
  });
});

describe('cadastro manual', () => {
  async function abrirCadastro() {
    const user = userEvent.setup();
    await screen.findByRole('heading', { name: /Honda Civic/ });
    await user.click(screen.getAllByRole('button', { name: 'Novo veículo' })[0]);
    return { user, dialogo: within(await screen.findByRole('dialog', { name: 'Novo veículo' })) };
  }

  it('bloqueia o cadastro enquanto faltar campo obrigatório, com aviso por campo', async () => {
    const api = mockApi({ ...base, 'GET /veiculos': pagina([civic]) });
    abrir();
    const { user, dialogo } = await abrirCadastro();

    await user.click(dialogo.getByRole('button', { name: 'Cadastrar veículo' }));

    for (const aviso of [
      'Informe a marca.',
      'Informe o modelo.',
      'Informe o ano.',
      'Informe o câmbio.',
      'Informe o combustível.',
      'Informe a quilometragem.',
      'Informe a cor.',
      'Informe o valor anunciado.',
      'Informe o nome do vendedor ou da empresa.',
    ]) {
      expect(dialogo.getByText(aviso)).toBeInTheDocument();
    }
    expect(api.doTipo('POST', '/veiculos')).toHaveLength(0);
  });

  it('envia o cadastro completo e abre os detalhes do veículo criado', async () => {
    const criado = veiculoFalso({ id: 'novo', marca: 'Fiat', modelo: 'Argo', ano: 2022 });
    const api = mockApi({
      ...base,
      'GET /veiculos': pagina([civic]),
      'POST /veiculos': criado,
      'GET /veiculos/novo': criado,
      'GET /veiculos/novo/historico': pagina([]),
    });
    const { user, dialogo } = await (async () => {
      abrir();
      return abrirCadastro();
    })();

    await user.type(dialogo.getByLabelText(/^Marca/), 'Fiat');
    await user.type(dialogo.getByLabelText(/^Modelo/), 'Argo');
    await user.type(dialogo.getByLabelText(/^Ano/), '2022');
    await user.selectOptions(dialogo.getByLabelText(/^Câmbio/), 'MANUAL');
    await user.selectOptions(dialogo.getByLabelText(/^Combustível/), 'FLEX');
    await user.type(dialogo.getByLabelText(/^Quilometragem/), '10.500');
    await user.type(dialogo.getByLabelText(/^Cor/), 'Branco');
    await user.type(dialogo.getByLabelText(/^Valor anunciado/), '79.900,50');
    await user.type(dialogo.getByLabelText(/^Vendedor/), 'Loja Y');
    await user.click(dialogo.getByRole('button', { name: 'Cadastrar veículo' }));

    await waitFor(() => expect(api.doTipo('POST', '/veiculos')).toHaveLength(1));
    expect(api.doTipo('POST', '/veiculos')[0].corpo).toMatchObject({
      marca: 'Fiat',
      modelo: 'Argo',
      versao: null,
      ano: 2022,
      cambio: 'MANUAL',
      quilometragem: 10500,
      valorAnunciado: 79900.5,
      valorDesejado: null,
      camposAutomaticos: [],
    });
    expect(await screen.findByRole('dialog', { name: /Fiat Argo/ })).toBeInTheDocument();
  });

  it('mostra no campo o erro devolvido pelo servidor', async () => {
    mockApi({
      ...base,
      'GET /veiculos': pagina([civic]),
      'POST /veiculos': falha(400, {
        message: 'Há campos inválidos.',
        fields: { valorAnunciado: 'O valor anunciado deve ser maior que zero.' },
      }),
    });
    abrir();
    const { user, dialogo } = await abrirCadastro();
    await user.type(dialogo.getByLabelText(/^Marca/), 'Fiat');
    await user.type(dialogo.getByLabelText(/^Modelo/), 'Argo');
    await user.type(dialogo.getByLabelText(/^Ano/), '2022');
    await user.selectOptions(dialogo.getByLabelText(/^Câmbio/), 'MANUAL');
    await user.selectOptions(dialogo.getByLabelText(/^Combustível/), 'FLEX');
    await user.type(dialogo.getByLabelText(/^Quilometragem/), '10');
    await user.type(dialogo.getByLabelText(/^Cor/), 'Branco');
    await user.type(dialogo.getByLabelText(/^Valor anunciado/), '1');
    await user.type(dialogo.getByLabelText(/^Vendedor/), 'Loja Y');
    await user.click(dialogo.getByRole('button', { name: 'Cadastrar veículo' }));

    expect(
      await dialogo.findByText('O valor anunciado deve ser maior que zero.'),
    ).toBeInTheDocument();
  });
});

describe('importação por link', () => {
  const link = 'https://www.olx.com.br/d/autos/civic';
  const resposta = {
    rascunho: {
      marca: 'Honda',
      modelo: 'Civic',
      versao: null,
      ano: 2020,
      cambio: 'AUTOMATICO',
      combustivel: 'FLEX',
      quilometragem: 48200,
      cor: null,
      valorAnunciado: 118900,
      vendedor: null,
      linkAnuncio: link,
      localizacao: 'São Paulo - SP',
    },
    camposAutomaticos: [
      'marca',
      'modelo',
      'ano',
      'cambio',
      'combustivel',
      'quilometragem',
      'valorAnunciado',
      'localizacao',
    ],
    fotos: [{ token: 'tok1', nomeOriginal: 'frente.jpg' }],
    avisos: ['Não encontramos: cor, vendedor ou empresa.'],
  };

  async function iniciar() {
    const user = userEvent.setup();
    await screen.findByRole('heading', { name: /Honda Civic/ });
    await user.click(screen.getAllByRole('button', { name: 'Importar por link' })[0]);
    const dialogo = within(await screen.findByRole('dialog', { name: 'Importar por link' }));
    await user.type(dialogo.getByLabelText(/Link do anúncio/), link);
    await user.click(dialogo.getByRole('button', { name: 'Importar dados' }));
    return user;
  }

  it('revisa os dados lidos antes de salvar, identifica os automáticos e envia as fotos', async () => {
    const api = mockApi({
      ...base,
      'GET /veiculos': pagina([civic]),
      'POST /importacoes': resposta,
      'POST /veiculos': veiculoFalso({ id: 'imp' }),
      'GET /veiculos/imp': veiculoFalso({ id: 'imp' }),
      'GET /veiculos/imp/historico': pagina([]),
    });
    abrir();
    const user = await iniciar();

    const revisao = within(await screen.findByRole('dialog', { name: 'Revisar dados importados' }));
    expect(revisao.getByLabelText(/^Marca/)).toHaveValue('Honda');
    expect(revisao.getByText('Não encontramos: cor, vendedor ou empresa.')).toBeInTheDocument();
    expect(revisao.getAllByText(/do anúncio/).length).toBeGreaterThan(3);
    expect(api.doTipo('POST', '/veiculos')).toHaveLength(0); // nada salvo ainda

    // Falta cor e vendedor: o cadastro é bloqueado.
    await user.click(revisao.getByRole('button', { name: 'Cadastrar veículo' }));
    expect(revisao.getByText('Informe a cor.')).toBeInTheDocument();
    expect(api.doTipo('POST', '/veiculos')).toHaveLength(0);

    await user.type(revisao.getByLabelText(/^Cor/), 'Prata');
    await user.type(revisao.getByLabelText(/^Vendedor/), 'Loja X');
    // Mudar um valor do anúncio tira a marca de "automático" desse campo.
    await user.clear(revisao.getByLabelText(/^Quilometragem/));
    await user.type(revisao.getByLabelText(/^Quilometragem/), '50000');
    await user.click(revisao.getByRole('button', { name: 'Cadastrar veículo' }));

    await waitFor(() => expect(api.doTipo('POST', '/veiculos')).toHaveLength(1));
    const corpo = api.doTipo('POST', '/veiculos')[0].corpo as Record<string, unknown>;
    expect(corpo.fotosImportadas).toEqual(['tok1']);
    expect(corpo.camposAutomaticos).toContain('marca');
    expect(corpo.camposAutomaticos).not.toContain('quilometragem');
    expect(corpo.linkAnuncio).toBe(link);
  });

  it('se a extração falhar, segue no cadastro manual com o link preenchido', async () => {
    mockApi({
      ...base,
      'GET /veiculos': pagina([civic]),
      'POST /importacoes': falha(422, { message: 'Não foi possível ler os dados desse anúncio.' }),
    });
    abrir();
    const user = await iniciar();

    expect(await screen.findByText(/Não foi possível ler esse anúncio/)).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Cadastrar manualmente' }));

    const formulario = within(await screen.findByRole('dialog'));
    expect(formulario.getByLabelText(/Link do anúncio/)).toHaveValue(link);
    expect(formulario.getByLabelText(/^Marca/)).toHaveValue('');
  });
});

describe('detalhes do veículo', () => {
  const comFipe = veiculoFalso({
    valorDesejado: 112000,
    estadoConservacao: 'BOM',
    fipe: {
      valor: 115000,
      mesReferencia: '2026-11',
      diferencaValor: 3900,
      diferencaPercentual: 3.39,
      classificacao: 'ACIMA',
      atualizadoEm: '2026-11-20T10:00:00Z',
    },
    fotos: [
      {
        id: 'f1',
        nomeOriginal: 'frente.jpg',
        tipoConteudo: 'image/jpeg',
        tamanhoBytes: 10,
        ordem: 0,
        origem: 'USUARIO',
      },
    ],
  });

  it('mostra todos os dados, a seção FIPE completa e "Não informado" nos ausentes', async () => {
    mockApi({
      ...base,
      'GET /veiculos': pagina([comFipe]),
      'GET /veiculos/v1': comFipe,
      'GET /veiculos/v1/historico': pagina([]),
    });
    const user = userEvent.setup();
    abrir();
    await user.click(await screen.findByRole('button', { name: /Honda Civic 2020/ }));

    const detalhes = within(
      await screen.findByRole('dialog', { name: /Honda Civic EXL 2.0 2020/ }),
    );
    const fipe = within(detalhes.getByRole('region', { name: 'Referência FIPE' }));
    expect(fipe.getByText('R$ 118.900,00')).toBeInTheDocument();
    expect(fipe.getByText('R$ 112.000,00')).toBeInTheDocument();
    expect(fipe.getByText('R$ 115.000,00')).toBeInTheDocument();
    expect(fipe.getByText('R$ 3.900,00')).toBeInTheDocument();
    expect(fipe.getByText('+3,39%')).toBeInTheDocument();
    expect(fipe.getByText('nov/2026')).toBeInTheDocument();
    expect(fipe.getAllByText('Acima da FIPE').length).toBeGreaterThan(0);

    const dados = within(detalhes.getByRole('region', { name: 'Dados do veículo' }));
    expect(dados.getAllByText('Não informado').length).toBeGreaterThan(3);
  });

  it('avisa "FIPE indisponível" quando não há referência', async () => {
    mockApi({
      ...base,
      'GET /veiculos': pagina([civic]),
      'GET /veiculos/v1': civic,
      'GET /veiculos/v1/historico': pagina([]),
    });
    const user = userEvent.setup();
    abrir();
    await user.click(await screen.findByRole('button', { name: /Honda Civic 2020/ }));
    const fipe = within(await screen.findByRole('region', { name: 'Referência FIPE' }));
    expect(fipe.getByText('FIPE indisponível')).toBeInTheDocument();
  });

  it('mostra o histórico do veículo com a origem manual ou bot', async () => {
    const api = mockApi({
      ...base,
      'GET /veiculos': pagina([civic]),
      'GET /veiculos/v1': civic,
      'GET /veiculos/v1/historico': (c) =>
        pagina(
          c.query.get('origem') === 'MANUAL'
            ? [
                eventoFalso({
                  id: 'm',
                  origem: 'MANUAL',
                  campo: 'Cor',
                  valorAnterior: 'Preta',
                  novoValor: 'Prata',
                }),
              ]
            : [
                eventoFalso({ id: 'b', origem: 'BOT' }),
                eventoFalso({
                  id: 'm',
                  origem: 'MANUAL',
                  campo: 'Cor',
                  valorAnterior: 'Preta',
                  novoValor: 'Prata',
                }),
              ],
        ),
    });
    const user = userEvent.setup();
    abrir();
    await user.click(await screen.findByRole('button', { name: /Honda Civic 2020/ }));
    const historico = within(await screen.findByRole('region', { name: 'Histórico do veículo' }));

    expect(await historico.findByText('bot')).toBeInTheDocument();
    expect(historico.getByText('manual')).toBeInTheDocument();

    await user.click(historico.getByRole('button', { name: 'Manual' }));
    await waitFor(() => expect(historico.queryByText('bot')).not.toBeInTheDocument());
    expect(api.doTipo('GET', '/veiculos/v1/historico').at(-1)!.query.get('origem')).toBe('MANUAL');
  });

  it('envia e remove fotos', async () => {
    const api = mockApi({
      ...base,
      'GET /veiculos': pagina([comFipe]),
      'GET /veiculos/v1': comFipe,
      'GET /veiculos/v1/historico': pagina([]),
      'POST /veiculos/v1/fotos': [],
      'DELETE /veiculos/v1/fotos/f1': undefined,
    });
    const user = userEvent.setup();
    abrir();
    await user.click(await screen.findByRole('button', { name: /Honda Civic 2020/ }));
    const galeria = within(await screen.findByRole('region', { name: 'Fotos' }));

    expect(galeria.getByRole('img', { name: /frente.jpg/ })).toBeInTheDocument();

    const arquivo = new File(['x'], 'nova.jpg', { type: 'image/jpeg' });
    await user.upload(galeria.getByLabelText('Escolher fotos'), arquivo);
    await waitFor(() => expect(api.doTipo('POST', '/veiculos/v1/fotos')).toHaveLength(1));
    const form = api.doTipo('POST', '/veiculos/v1/fotos')[0].corpo as FormData;
    expect((form.get('arquivos') as File).name).toBe('nova.jpg');

    await user.click(galeria.getByRole('button', { name: 'Remover esta foto' }));
    await user.click(await screen.findByRole('button', { name: 'Remover foto' }));
    await waitFor(() => expect(api.doTipo('DELETE', '/veiculos/v1/fotos/f1')).toHaveLength(1));
  });
});

describe('histórico geral na lateral', () => {
  const eventos = [
    eventoFalso({ id: 'b', origem: 'BOT', veiculo: 'Honda Civic 2020' }),
    eventoFalso({
      id: 'm',
      origem: 'MANUAL',
      veiculo: 'Toyota Corolla 2018',
      veiculoId: 'v2',
      campo: 'Estado',
      valorAnterior: 'Disponível',
      novoValor: 'Em negociação',
    }),
  ];

  it('mostra todos os campos do evento e diferencia manual de bot', async () => {
    mockApi({
      ...base,
      'GET /veiculos': pagina([civic, corolla]),
      'GET /historico': pagina(eventos),
    });
    abrir();
    const lateral = within(await screen.findByRole('complementary', { name: 'Histórico geral' }));

    expect(await lateral.findByText('Honda Civic 2020')).toBeInTheDocument();
    expect(lateral.getByText('Valor anunciado:')).toBeInTheDocument();
    expect(lateral.getByText('118900.00')).toBeInTheDocument();
    expect(lateral.getByText('112500.00')).toBeInTheDocument();
    expect(lateral.getByText('bot')).toBeInTheDocument();
    expect(lateral.getByText('manual')).toBeInTheDocument();
    expect(lateral.getAllByText(/\d{2}\/\d{2}\/\d{4}/).length).toBe(2);
    const itens = lateral.getAllByRole('listitem');
    expect(itens[0]).toHaveAttribute('data-origem', 'bot');
    expect(itens[1]).toHaveAttribute('data-origem', 'manual');
  });

  it('filtra por origem, data e veículo, combinados', async () => {
    const api = mockApi({
      ...base,
      'GET /veiculos': pagina([civic, corolla]),
      'GET /historico': pagina(eventos),
    });
    const user = userEvent.setup();
    abrir();
    const lateral = within(await screen.findByRole('complementary', { name: 'Histórico geral' }));
    await lateral.findByText('Honda Civic 2020');

    await user.click(lateral.getByRole('button', { name: 'Bot' }));
    await user.type(lateral.getByLabelText('Data inicial'), '2026-11-01');
    await user.selectOptions(lateral.getByLabelText('Veículo'), 'v2');

    await waitFor(() => {
      const q = api.doTipo('GET', '/historico').at(-1)!.query;
      expect(q.get('origem')).toBe('BOT');
      expect(q.get('de')).toBe('2026-11-01');
      expect(q.get('veiculoId')).toBe('v2');
    });
  });

  it('clicar no veículo do evento abre os detalhes dele', async () => {
    mockApi({
      ...base,
      'GET /veiculos': pagina([civic, corolla]),
      'GET /historico': pagina(eventos),
      'GET /veiculos/v2': corolla,
      'GET /veiculos/v2/historico': pagina([]),
    });
    const user = userEvent.setup();
    const router = abrir();
    const lateral = within(await screen.findByRole('complementary', { name: 'Histórico geral' }));
    await user.click(await lateral.findByRole('button', { name: 'Toyota Corolla 2018' }));

    expect(await screen.findByRole('dialog', { name: /Toyota Corolla 2018/ })).toBeInTheDocument();
    expect(router.state.location.search).toContain('veiculo=v2');
  });

  it('carrega mais eventos aos poucos', async () => {
    const api = mockApi({
      ...base,
      'GET /veiculos': pagina([civic]),
      'GET /historico': (c) =>
        c.query.get('page') === '1'
          ? pagina([eventoFalso({ id: 'x2', campo: 'Cor' })], { pagina: 1, total: 21 })
          : pagina([eventoFalso({ id: 'x1' })], { pagina: 0, total: 21 }),
    });
    const user = userEvent.setup();
    abrir();
    const lateral = within(await screen.findByRole('complementary', { name: 'Histórico geral' }));
    await user.click(await lateral.findByRole('button', { name: 'Carregar mais' }));
    expect(await lateral.findByText('Cor:')).toBeInTheDocument();
    expect(api.doTipo('GET', '/historico').some((c) => c.query.get('page') === '1')).toBe(true);
  });

  it('mostra erro com nova tentativa e vazio com orientação', async () => {
    mockApi({ ...base, 'GET /veiculos': pagina([civic]), 'GET /historico': falha(500) });
    abrir();
    const lateral = within(await screen.findByRole('complementary', { name: 'Histórico geral' }));
    expect(
      await lateral.findByText('Não foi possível carregar o histórico', {}, { timeout: 4000 }),
    ).toBeInTheDocument();
  });
});
