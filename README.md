# AutoCompare

> **Para rodar o projeto:** veja [docs/DESENVOLVIMENTO.md](docs/DESENVOLVIMENTO.md). Front-end em React (publicado na Vercel), back-end em Java/Spring Boot e PostgreSQL rodando no seu computador. O restante deste README é a especificação do produto.

## 1. Visão geral

O **AutoCompare** é uma aplicação web desenvolvida para auxiliar o usuário na organização, análise e comparação de veículos disponíveis para compra.

A plataforma permite cadastrar veículos encontrados em diferentes plataformas de anúncios, acompanhar alterações nas informações dos anúncios, registrar simulações de financiamento e propostas recebidas de instituições financeiras e comparar veículos para identificar as melhores oportunidades de compra.

O objetivo principal é centralizar informações que normalmente ficam espalhadas em diferentes sites, planilhas, conversas e anotações.

### Objetivos principais

- Organizar veículos que estão sendo considerados para compra.
- Centralizar informações dos anúncios.
- Acompanhar alterações nos dados dos veículos.
- Consultar referências de preço da Tabela FIPE.
- Registrar e comparar propostas de financiamento.
- Comparar veículos utilizando critérios objetivos.
- Gerar avaliações e rankings para auxiliar na decisão de compra.
- Preservar o histórico de veículos e comparações.

---

# 2. Estrutura de navegação

A aplicação terá exatamente três painéis principais:

1. **Veículos**
2. **Financeiro**
3. **Comparador**

Não haverá um quarto painel de Dashboard.

Funcionalidades complementares, como cadastro, edição, detalhes, configurações e gerenciamento de registros, deverão ser abertas por meio de popups, modais ou janelas de detalhes.

## 2.1. Painel Veículos

Responsável pelo cadastro, organização, acompanhamento e consulta dos veículos.

## 2.2. Painel Financeiro

Responsável pelo gerenciamento de simulações próprias e propostas de financiamento recebidas.

## 2.3. Painel Comparador

Responsável pela comparação dos veículos cadastrados, utilizando critérios técnicos, financeiros relacionados ao preço do próprio carro, conservação e procedência.

---

# 3. Painel Veículos

## 3.1. Objetivo

Permitir que o usuário registre e organize veículos encontrados em plataformas como OLX, Webmotors, iCarros e outros sites de anúncios.

Todos os veículos cadastrados deverão possuir uma estrutura padronizada de informações, independentemente da forma de cadastro.

## 3.2. Formas de cadastro

O sistema deverá disponibilizar duas formas de registro:

- Cadastro manual.
- Importação por link do anúncio.

### Cadastro manual

O usuário preencherá os campos disponíveis e poderá adicionar fotografias e observações.

### Importação por link

O usuário informará o endereço do anúncio.

O sistema tentará identificar e extrair automaticamente as informações disponíveis na página.

Após a extração, o usuário deverá revisar os dados antes de concluir o cadastro.

A importação automática não deverá ser considerada garantida, pois algumas plataformas podem restringir o acesso automatizado às informações.

Caso a extração não seja possível, o usuário deverá conseguir concluir o cadastro manualmente.

**Regra:** cadastro manual e importação por link deverão utilizar exatamente os mesmos campos, validações e estrutura de registro.

## 3.3. Campos do veículo

### Campos obrigatórios

1. Marca.
2. Modelo.
3. Ano.
4. Câmbio.
5. Combustível.
6. Quilometragem.
7. Cor.
8. Valor anunciado.
9. Nome do vendedor ou empresa.

O cadastro somente poderá ser concluído quando todos os campos obrigatórios estiverem preenchidos.

### Campos opcionais

1. Link do anúncio.
2. Valor desejado por negociação.
3. Localização do veículo.
4. Estado de conservação.
5. Histórico de manutenção.
6. Histórico de acidentes.
7. Quantidade de proprietários.
8. Documentação.
9. Observações adicionais.
10. Fotografias do veículo.

## 3.4. Fotografias

O sistema deverá permitir:

- Importar fotografias do anúncio quando tecnicamente possível e permitido.
- Adicionar fotografias manualmente.
- Consultar as imagens dentro do cadastro do veículo.

A indisponibilidade de imagens na importação não deverá impedir o cadastro.

## 3.5. Estados dos veículos

Todos os veículos deverão possuir um estado.

Estados disponíveis:

- Disponível.
- Em negociação.
- Vendido/Indisponível.
- Descartado.

O estado deverá:

- Ser apresentado diretamente na listagem.
- Poder ser alterado sem abrir o formulário de edição.
- Ser atualizado no histórico do veículo.
- Permanecer registrado mesmo quando o anúncio original deixar de existir.

Os veículos vendidos, indisponíveis ou descartados não deverão ser excluídos automaticamente.

## 3.6. Listagem de veículos

O usuário poderá visualizar os veículos em dois formatos:

- Cards.
- Tabela.

Deverá existir uma opção para alternar entre as visualizações.

### Filtros

- Estado.
- Marca.
- Modelo.
- Ano.
- Preço.

Os filtros poderão ser combinados.

### Ordenação

- Preço.
- Ano.
- Quilometragem.

## 3.7. Tabela FIPE

Cada veículo deverá possuir uma seção de referência de preço baseada na Tabela FIPE.

Informações apresentadas:

- Valor anunciado.
- Valor desejado por negociação.
- Valor de referência FIPE.
- Diferença em reais em relação à FIPE.
- Diferença percentual.
- Classificação do preço.

Classificações:

- Acima da FIPE.
- Abaixo da FIPE.
- Igual à FIPE.
- FIPE indisponível.

O cálculo percentual deverá utilizar o valor FIPE como referência:

Diferença percentual = ((Valor anunciado - Valor FIPE) / Valor FIPE) × 100

A comparação deverá utilizar exclusivamente o valor anunciado como preço principal.

O valor desejado por negociação deverá permanecer disponível para consulta, mas não substituirá o valor anunciado na comparação com a FIPE.

A consulta deverá considerar a correspondência correta de marca, modelo, versão e ano-modelo, quando disponível.

O sistema deverá apresentar o mês de referência do valor FIPE utilizado.

Caso não encontre uma correspondência confiável, deverá informar que o valor não está disponível.

Alterações automáticas no valor FIPE deverão ser registradas no histórico, identificadas como `bot`.

## 3.8. Histórico geral

O painel Veículos deverá apresentar um histórico geral no lado direito da área de listagem e cadastro.

Esse histórico deverá reunir alterações realizadas em todos os veículos.

Cada evento deverá apresentar:

- Veículo relacionado.
- Informação alterada.
- Valor anterior.
- Novo valor.
- Data e horário.
- Origem da alteração.

### Identificação das alterações

- `manual`: alteração realizada pelo usuário.
- `bot`: alteração realizada automaticamente pelo sistema.

### Filtros do histórico

- Origem da alteração.
- Data.
- Veículo.

Os filtros poderão ser combinados.

## 3.9. Histórico individual

Cada cadastro de veículo deverá possuir seu próprio histórico.

O usuário poderá consultar as alterações específicas daquele veículo, incluindo informações atualizadas automaticamente.

Quando um anúncio for removido ou ficar indisponível, o sistema deverá registrar essa ocorrência sem excluir o cadastro original.

O sistema não deverá presumir que um anúncio removido significa necessariamente que o veículo foi vendido.

---

# 4. Painel Financeiro

## 4.1. Objetivo

Centralizar simulações próprias de financiamento e propostas recebidas de instituições financeiras.

O painel poderá ser utilizado independentemente do cadastro de veículos.

Cada registro poderá estar vinculado a um veículo, mas essa associação será opcional.

## 4.2. Tipos de registros

Existirão dois tipos de registros:

1. Simulação própria.
2. Proposta recebida.

Todos os registros deverão aparecer em uma única listagem.

## 4.3. Simulação própria

Representa uma simulação criada pelo usuário, na qual o sistema realizará os cálculos financeiros.

### Campos obrigatórios

- Valor do veículo.
- Valor de entrada.
- Taxa de juros mensal.
- Quantidade de parcelas.

### Campos opcionais

- Instituição financeira.
- Veículo relacionado.
- Observações.

### Resultados calculados

O sistema deverá apresentar:

- Valor financiado.
- Valor da parcela.
- Total pago nas parcelas.
- Total desembolsado, incluindo a entrada.
- Total de juros pagos.

Os valores deverão ser identificados como calculados pelo sistema.

## 4.4. Proposta recebida

Representa uma proposta apresentada por uma instituição financeira e registrada manualmente pelo usuário.

### Campos obrigatórios

- Valor do veículo.
- Valor de entrada.
- Valor financiado.
- Instituição financeira.
- Quantidade de parcelas.
- Valor da parcela.

### Campos opcionais

- Taxa de juros mensal.
- Veículo relacionado.
- Observações.

Os valores informados deverão ser preservados.

O sistema não deverá recalcular ou substituir os valores originais da proposta recebida.

Valores derivados poderão ser apresentados separadamente, desde que identificados como calculados.

## 4.5. Instituições financeiras

O usuário poderá cadastrar instituições financeiras livremente.

Não deverá existir uma lista fechada de instituições.

Campos:

- Nome.
- Tipo de instituição.
- Observações.

O sistema deverá permitir cadastrar, consultar e editar instituições.

## 4.6. Gerenciamento dos registros financeiros

Cada registro deverá permitir:

- Criar.
- Consultar.
- Editar.
- Duplicar.
- Excluir.

A duplicação deverá gerar um novo registro independente, utilizando os dados do registro original como referência.

## 4.7. Status das propostas

As propostas recebidas deverão possuir um status:

- Em análise.
- Aprovada.
- Recusada.

O usuário poderá alterar o status manualmente.

Simulações próprias não deverão possuir status.

## 4.8. Associação com veículos

A associação de um registro financeiro a um veículo será opcional.

O usuário poderá:

- Criar um registro sem veículo.
- Associar um veículo posteriormente.
- Remover uma associação existente.
- Alterar o veículo relacionado.

A alteração da associação não poderá modificar os valores financeiros registrados.

## 4.9. Listagem financeira

Todos os registros deverão aparecer em uma única lista.

Informações apresentadas:

- Identificador do registro.
- Tipo de registro.
- Instituição financeira.
- Veículo relacionado.
- Valor do veículo.
- Valor de entrada.
- Valor financiado.
- Quantidade de parcelas.
- Valor da parcela.
- Status.
- Data de criação.

### Filtros

- Tipo de registro.
- Instituição financeira.
- Status.
- Veículo associado.

Os filtros poderão ser combinados.

A ordenação padrão será por data de criação, do mais recente para o mais antigo.

## 4.10. Comparação financeira

O usuário poderá selecionar registros financeiros para realizar comparações.

Será permitido comparar:

- Registros relacionados ao mesmo veículo.
- Registros relacionados a veículos diferentes.
- Simulações próprias e propostas recebidas em conjunto.

Não haverá limite de quantidade de registros selecionados.

### Indicadores apresentados

- Veículo relacionado.
- Instituição financeira.
- Tipo de registro.
- Valor do veículo.
- Valor de entrada.
- Valor financiado.
- Taxa de juros mensal.
- Quantidade de parcelas.
- Valor da parcela.
- Total pago nas parcelas.
- Total desembolsado.
- Total de juros, quando calculável.

Informações ausentes deverão aparecer como "Não informado".

O sistema deverá diferenciar valores informados pelo usuário de valores calculados automaticamente.

### Destaques

O sistema poderá destacar os melhores resultados por indicador, quando houver dados suficientes e comparáveis.

Exemplos:

- Menor parcela.
- Menor entrada.
- Menor desembolso total.
- Menor valor de juros.
- Menor prazo.

Não deverá existir um vencedor geral automático.

### Salvamento

O usuário poderá salvar comparações financeiras e consultá-las posteriormente.

Uma comparação salva deverá preservar os valores utilizados no momento de sua criação.

Alterações posteriores nos registros financeiros não deverão modificar comparações antigas.

As comparações financeiras serão consultadas exclusivamente dentro da aplicação.

Não haverá exportação para PDF ou Excel no escopo definido.

---

# 5. Painel Comparador

## 5.1. Objetivo

Permitir comparar veículos cadastrados no AutoCompare, auxiliando o usuário a identificar as melhores oportunidades de compra.

O Comparador deverá considerar exclusivamente os veículos.

Não deverá utilizar simulações próprias, propostas recebidas ou dados do painel Financeiro para formar a pontuação ou o ranking.

## 5.2. Seleção de veículos

Os veículos deverão ser selecionados manualmente pelo usuário.

Regras:

- Somente veículos cadastrados poderão participar.
- Não haverá limite de quantidade de veículos.
- Não será permitido selecionar o mesmo veículo mais de uma vez na mesma comparação.
- Será permitido comparar marcas, modelos e anos diferentes.
- Será permitido comparar veículos com informações incompletas.
- O usuário poderá remover veículos da seleção.
- A comparação não poderá alterar os cadastros originais.

Informações ausentes deverão ser apresentadas como "Não informado".

## 5.3. Critérios exibidos

Todos os critérios disponíveis deverão aparecer automaticamente.

Os critérios serão organizados por categorias.

O usuário poderá ocultar ou reexibir categorias conforme sua preferência.

A personalização da visualização não poderá modificar os dados originais dos veículos.

### Categorias e informações

| Categoria | Informações |
|---|---|
| Identificação | Marca, modelo, ano e cor |
| Características | Câmbio e combustível |
| Uso | Quilometragem |
| Preço | Valor anunciado e valor desejado por negociação |
| Referência de mercado | Valor FIPE e diferença percentual |
| Conservação | Estado de conservação |
| Histórico | Manutenção e acidentes |
| Procedência | Quantidade de proprietários |
| Documentação | Situação documental |
| Observações | Informações adicionais |

## 5.4. Tipos de comparação

O usuário poderá escolher entre dois formatos.

### Tipo 1 — Comparação com destaques

O sistema apresentará os veículos lado a lado e identificará vantagens e desvantagens com base nos dados disponíveis.

Exemplos:

- Menor preço anunciado.
- Menor quilometragem.
- Ano mais recente.
- Melhor estado de conservação informado.
- Histórico de manutenção mais completo.
- Ausência de acidentes registrados.

Os destaques deverão utilizar apenas informações disponíveis e comparáveis.

O sistema não deverá presumir que informações ausentes representam vantagens ou desvantagens.

### Tipo 2 — Comparação com pontuação

O sistema atribuirá pontuações aos veículos e apresentará um ranking.

A avaliação deverá ser transparente e permitir consultar como cada critério contribuiu para a pontuação final.

## 5.5. Modos de pontuação

Existirão dois modos:

### Pontuação padrão

O sistema utilizará pesos previamente definidos.

Todos os veículos participantes serão avaliados utilizando os mesmos critérios e pesos.

### Pontuação personalizada

O usuário poderá definir a importância de cada critério.

Critérios com maior peso terão maior influência na pontuação final.

O sistema deverá normalizar os pesos para permitir uma comparação consistente.

O usuário poderá ajustar os pesos antes de executar a comparação.

## 5.6. Pesos da pontuação padrão

A distribuição padrão será:

| Critério | Peso |
|---|---:|
| Documentação | 20% |
| Estado de conservação | 20% |
| Histórico de acidentes | 15% |
| Histórico de manutenção | 15% |
| Quantidade de proprietários | 10% |
| Preço em relação à FIPE | 10% |
| Quilometragem | 5% |
| Ano do veículo | 5% |
| **Total** | **100%** |

## 5.7. Avaliação dos critérios

### Documentação — 20%

Classificações:

- Regular: pontuação máxima.
- Com pendências: pontuação reduzida.
- Irregular: pontuação mínima.
- Não informado: sem avaliação.

### Estado de conservação — 20%

Classificações:

- Excelente: pontuação máxima.
- Bom: pontuação alta.
- Regular: pontuação intermediária.
- Ruim: pontuação mínima.
- Não informado: sem avaliação.

### Histórico de acidentes — 15%

Classificações:

- Sem acidentes registrados: pontuação máxima.
- Acidentes leves: pontuação alta.
- Acidentes moderados: pontuação intermediária.
- Acidentes graves: pontuação mínima.
- Não informado: sem avaliação.

A ausência de registros não deverá ser interpretada automaticamente como prova de que o veículo nunca sofreu acidentes.

### Histórico de manutenção — 15%

Classificações:

- Completo: pontuação máxima.
- Bom: pontuação alta.
- Parcial: pontuação intermediária.
- Sem histórico: pontuação mínima.
- Não informado: sem avaliação.

O sistema deverá diferenciar "Sem histórico" de "Não informado".

Um histórico completo deverá possuir registros ou comprovantes de manutenção.

### Quantidade de proprietários — 10%

Classificações:

- 1 proprietário: pontuação máxima.
- 2 proprietários: pontuação alta.
- 3 proprietários: pontuação intermediária.
- 4 ou mais proprietários: pontuação mínima.
- Não informado: sem avaliação.

A classificação deverá ser determinada automaticamente a partir da quantidade cadastrada.

### Preço em relação à FIPE — 10%

A avaliação considerará exclusivamente o valor anunciado do veículo em relação ao valor FIPE.

Classificações:

- Abaixo da FIPE: potencial oportunidade.
- Igual à FIPE: dentro da referência.
- Acima da FIPE: preço acima da referência.
- FIPE indisponível: sem avaliação.

O sistema deverá apresentar a diferença percentual e em reais.

O valor desejado por negociação não deverá influenciar a pontuação desse critério.

Estar abaixo da FIPE não significa automaticamente que o veículo é uma boa compra. A avaliação deverá ser interpretada em conjunto com os demais critérios.

### Quilometragem — 5%

Classificações:

- Quilometragem baixa para o ano: pontuação máxima.
- Quilometragem adequada: pontuação alta.
- Quilometragem elevada: pontuação intermediária.
- Quilometragem muito elevada: pontuação mínima.
- Não informado: sem avaliação.

A avaliação deverá considerar a quilometragem em relação ao ano do veículo.

### Ano do veículo — 5%

Classificações:

- Ano mais recente: pontuação máxima.
- Anos intermediários: pontuação proporcional.
- Ano mais antigo: pontuação menor.
- Não informado: sem avaliação.

A avaliação deverá utilizar o ano cadastrado no veículo.

## 5.8. Transparência da pontuação

Em ambos os modos de pontuação, o sistema deverá:

- Exibir a pontuação individual de cada veículo.
- Apresentar o ranking geral.
- Mostrar a contribuição de cada critério.
- Identificar informações não fornecidas.
- Não atribuir automaticamente vantagens ou penalidades arbitrárias a informações ausentes.
- Permitir empates quando os resultados forem equivalentes.

## 5.9. Salvamento de comparações

Após executar uma comparação, o usuário poderá:

- Visualizar o resultado na tela.
- Salvar a comparação.
- Definir um nome personalizado.
- Consultar comparações anteriores.
- Excluir comparações salvas sem excluir os veículos envolvidos.

Cada comparação salva deverá possuir:

- Identificador próprio.
- Nome definido pelo usuário.
- Data e horário de criação.
- Tipo de comparação utilizado.
- Lista de veículos participantes.

### Preservação dos resultados

Uma comparação salva deverá preservar uma fotografia dos dados utilizados no momento de sua criação.

Alterações posteriores nos cadastros não deverão modificar os resultados antigos.

A exclusão de um veículo não deverá apagar automaticamente comparações salvas que o contenham.

---

# 6. Regras de negócio gerais

## 6.1. Integridade dos registros

Os registros deverão ser preservados independentemente da disponibilidade dos anúncios originais.

A remoção de um anúncio não deverá excluir automaticamente o veículo cadastrado.

## 6.2. Histórico de alterações

Alterações automáticas e manuais deverão ser identificadas corretamente.

- `manual`: alterações realizadas pelo usuário.
- `bot`: alterações realizadas automaticamente.

## 6.3. Origem das informações

O sistema deverá diferenciar informações cadastradas pelo usuário de informações obtidas automaticamente.

## 6.4. Dados ausentes

Informações não fornecidas deverão ser identificadas como "Não informado".

O sistema não deverá inventar informações para completar cadastros ou comparações.

## 6.5. Independência dos módulos

Os três painéis deverão possuir responsabilidades próprias.

O Financeiro poderá se relacionar com veículos, mas a comparação geral dos veículos não deverá depender de dados financeiros.

## 6.6. Preservação de comparações

Comparações salvas deverão preservar os dados utilizados no momento da execução.

Alterações posteriores não deverão modificar registros históricos.

---

# 7. Requisitos funcionais

### RF — Painel Veículos

- RF001: Permitir cadastro manual de veículos.
- RF002: Permitir cadastro por link de anúncio.
- RF003: Utilizar os mesmos campos e validações nos dois métodos.
- RF004: Validar os nove campos obrigatórios.
- RF005: Permitir cadastro de fotografias.
- RF006: Permitir edição dos veículos.
- RF007: Permitir alteração de estado diretamente na listagem.
- RF008: Exibir veículos em cards e tabela.
- RF009: Permitir filtros combinados.
- RF010: Permitir ordenação por preço, ano e quilometragem.
- RF011: Consultar e apresentar referência FIPE.
- RF012: Calcular diferença percentual e em reais em relação à FIPE.
- RF013: Registrar alterações manuais e automáticas.
- RF014: Apresentar histórico geral.
- RF015: Apresentar histórico individual.
- RF016: Preservar registros quando anúncios forem removidos.

### RF — Painel Financeiro

- RF017: Criar simulações próprias.
- RF018: Calcular os resultados das simulações.
- RF019: Cadastrar propostas recebidas.
- RF020: Preservar os valores originais das propostas.
- RF021: Permitir cadastro de instituições financeiras.
- RF022: Permitir edição dos registros.
- RF023: Permitir duplicação dos registros.
- RF024: Permitir exclusão dos registros.
- RF025: Permitir associação opcional com veículos.
- RF026: Permitir alteração da associação.
- RF027: Permitir alteração do status das propostas.
- RF028: Exibir todos os registros em uma lista única.
- RF029: Permitir filtros combinados.
- RF030: Comparar múltiplos registros financeiros.
- RF031: Destacar indicadores financeiros comparáveis.
- RF032: Salvar comparações financeiras.
- RF033: Preservar os dados históricos das comparações.

### RF — Painel Comparador

- RF034: Permitir seleção manual de veículos cadastrados.
- RF035: Permitir quantidade ilimitada de veículos.
- RF036: Impedir duplicidade na seleção.
- RF037: Permitir remoção de veículos da seleção.
- RF038: Exibir todos os critérios disponíveis.
- RF039: Permitir personalização dos critérios exibidos.
- RF040: Permitir comparação com destaques.
- RF041: Permitir comparação com pontuação.
- RF042: Disponibilizar pontuação padrão.
- RF043: Disponibilizar pontuação personalizada.
- RF044: Calcular pontuações com base nos pesos definidos.
- RF045: Apresentar ranking.
- RF046: Apresentar contribuição individual dos critérios.
- RF047: Tratar informações não fornecidas.
- RF048: Salvar comparações.
- RF049: Permitir nome personalizado.
- RF050: Consultar comparações anteriores.
- RF051: Excluir comparações sem excluir veículos.
- RF052: Preservar os resultados históricos.

---

# 8. Requisitos não funcionais

Os seguintes requisitos deverão orientar a construção da aplicação:

### Usabilidade

- Interface simples e intuitiva.
- Navegação organizada em três painéis.
- Formulários de fácil preenchimento.
- Modais e popups para funcionalidades complementares.
- Informações importantes apresentadas de forma clara.

### Consistência

- Os mesmos campos e regras deverão ser utilizados independentemente da origem do cadastro.
- Os cálculos deverão ser consistentes.
- Os resultados de comparações salvas deverão permanecer preservados.

### Confiabilidade

- O sistema não deverá inventar informações.
- Falhas de importação não deverão impedir o cadastro manual.
- Alterações automáticas deverão ser registradas.
- Dados financeiros fornecidos por instituições deverão ser preservados.

### Manutenibilidade

- As regras de negócio deverão ser organizadas de maneira que possam ser evoluídas sem comprometer os demais módulos.

### Acesso

- A aplicação não terá login, senha nem contas de usuário: ela abrirá direto nos painéis.
- Todos os registros ficarão disponíveis para quem usar a aplicação.

---

# 9. Experiência de utilização

A aplicação deverá manter uma estrutura simples, com três painéis principais.

Funcionalidades complementares deverão ser acessadas por modais ou janelas de detalhes.

### Fluxo de utilização — Veículos

1. Usuário acessa o painel Veículos.
2. Cadastra manualmente um veículo ou importa um anúncio.
3. Revisa as informações.
4. Conclui o cadastro.
5. Consulta o veículo na listagem.
6. Acompanha alterações e histórico.
7. Consulta o valor FIPE.

### Fluxo de utilização — Financeiro

1. Usuário acessa o painel Financeiro.
2. Cria uma simulação própria ou registra uma proposta recebida.
3. Informa os valores.
4. Associa um veículo, se desejar.
5. Consulta os registros.
6. Compara diferentes propostas e simulações.
7. Salva comparações financeiras.

### Fluxo de utilização — Comparador

1. Usuário acessa o painel Comparador.
2. Seleciona manualmente os veículos cadastrados.
3. Escolhe o tipo de comparação.
4. Personaliza os critérios exibidos, se desejar.
5. Se escolher pontuação, define o modo padrão ou personalizado.
6. Executa a comparação.
7. Analisa os resultados.
8. Salva a comparação para consulta futura.

---

# 10. Escopo do MVP

A primeira versão do AutoCompare deverá priorizar as funcionalidades essenciais dos três painéis.

### Veículos

- Cadastro manual.
- Importação por link, quando possível.
- Validação dos campos obrigatórios.
- Listagem em cards e tabela.
- Filtros e ordenação.
- Estados dos veículos.
- Fotografias.
- Histórico geral e individual.
- Consulta FIPE e diferença percentual.

### Financeiro

- Simulação própria.
- Registro de proposta recebida.
- Cadastro de instituições.
- Associação opcional com veículos.
- Gerenciamento dos registros.
- Comparação financeira.
- Salvamento das comparações.

### Comparador

- Seleção manual de veículos.
- Comparação com destaques.
- Comparação com pontuação.
- Pontuação padrão.
- Pontuação personalizada.
- Ranking.
- Salvamento de comparações.
- Preservação de resultados históricos.

---

# 11. Decisões tomadas antes da implementação

Os pontos que a especificação deixava em aberto foram decididos, com valores concretos, em
[docs/DECISOES.md](docs/DECISOES.md). Resumo:

## 11.1. Cálculos financeiros

- Tabela Price; arredondamento em 2 casas (`HALF_UP`) só no resultado final, com a parcela arredondada primeiro.
- Proposta recebida exige todos os campos obrigatórios; os valores informados nunca são recalculados.

## 11.2. Pontuação do Comparador

- Cada classificação vale de 0 a 100 (máxima 100, alta 75, intermediária 50, mínima 0).
- FIPE: abaixo (menos de −2%) 100, dentro (−2% a +2%) 70, acima (até +10%) 35, muito acima 0.
- Quilometragem por ano de uso: até 10 mil 100, até 15 mil 75, até 25 mil 50, acima 0.
- Ano proporcional entre o mais antigo e o mais recente da comparação.
- Critério sem informação fica fora da nota e os pesos dos demais são renormalizados.
- Empate: mesma posição e a seguinte pula (1º, 2º, 2º, 4º).

## 11.3. Consulta FIPE

- API pública da Parallelum, conferida uma vez por dia (cada veículo, no máximo a cada 7 dias).
- Sem correspondência confiável ou fonte fora do ar: "FIPE indisponível", sem estimar valor.

## 11.4. Atualização automática de anúncios

- A cada 12 horas; só valor anunciado e disponibilidade do anúncio; anúncio removido gera evento, sem excluir nem
  mudar o estado. Plataformas: OLX, Webmotors e iCarros.

## 11.5. Estados no Comparador

- Disponível e Em negociação aparecem desde o início; Vendido/Indisponível e Descartado só com o filtro ligado.

## 11.6. Histórico

- Eventos nunca são excluídos automaticamente, nem quando o veículo é excluído.

# 12. Diretriz final do produto

O AutoCompare deverá funcionar como uma ferramenta pessoal de organização e apoio à decisão de compra de veículos.

A aplicação não deverá tomar decisões pelo usuário, mas apresentar informações organizadas, comparações transparentes e indicadores objetivos para facilitar a escolha.

A prioridade será garantir integridade dos dados, facilidade de utilização, transparência dos cálculos e preservação do histórico.

**AutoCompare — Organize, analise e escolha melhor.**