# Decisões da especificação

Decisões que a seção 11 do README deixava em aberto. Os valores abaixo são os que o código implementa.
Se algum valor mudar, mude aqui e no código juntos.

## 1. Campos de avaliação do veículo (base da pontuação)

Para a pontuação e os destaques do Comparador serem determinísticos, os campos opcionais da seção 3.3
usam valores fixos (o texto livre continua em `observacoes`).

| Campo da API | Valores aceitos |
| --- | --- |
| `estadoConservacao` | `EXCELENTE`, `BOM`, `REGULAR`, `RUIM` |
| `historicoManutencao` | `COMPLETO`, `BOM`, `PARCIAL`, `SEM_HISTORICO` |
| `historicoAcidentes` | `SEM_ACIDENTES`, `LEVES`, `MODERADOS`, `GRAVES` |
| `documentacao` | `REGULAR`, `COM_PENDENCIAS`, `IRREGULAR` |
| `quantidadeProprietarios` | número inteiro, 1 ou mais |

Campo vazio (`null`) = "Não informado". `SEM_HISTORICO` (manutenção) é diferente de "Não informado".
Câmbio: `MANUAL`, `AUTOMATICO`, `CVT`, `AUTOMATIZADO`. Combustível: `GASOLINA`, `ETANOL`, `FLEX`, `DIESEL`,
`ELETRICO`, `HIBRIDO`, `GNV`.

## 2. Cálculos financeiros (11.1)

- **Método:** Tabela Price (parcelas fixas). Com `i` = taxa mensal ÷ 100, `n` = parcelas e `PV` = valor financiado:
  `parcela = PV × i / (1 − (1 + i)^−n)`. Com taxa 0, `parcela = PV ÷ n`.
- **Simulação própria:** `valorFinanciado = valorVeiculo − entrada` (a entrada precisa ser menor que o valor do veículo).
- **Arredondamento:** só no resultado final, em 2 casas, `HALF_UP`. Contas intermediárias usam `BigDecimal` com
  `MathContext.DECIMAL128`. O valor da parcela é arredondado primeiro e os totais são calculados a partir dele:
  - `totalParcelas = parcela × n`
  - `totalDesembolsado = totalParcelas + entrada`
  - `totalJuros = totalParcelas − valorFinanciado`
- **Proposta recebida:** os valores informados nunca são alterados. Os campos obrigatórios (valor do veículo, entrada,
  valor financiado, instituição, parcelas e valor da parcela) são exigidos; sem eles o cadastro é recusado, portanto
  não existe proposta "incompleta". Taxa mensal é opcional (fica `null` se não vier). Os derivados `totalParcelas`,
  `totalDesembolsado` e `totalJuros` são calculados com as mesmas fórmulas acima e devolvidos separados, em `calculado`.

## 3. Pontuação do Comparador (11.2)

**Valor de cada classificação** (escala 0 a 100):

| Critério (peso padrão) | Classificação → pontos |
| --- | --- |
| Documentação (20%) | `REGULAR` 100 · `COM_PENDENCIAS` 50 · `IRREGULAR` 0 |
| Estado de conservação (20%) | `EXCELENTE` 100 · `BOM` 75 · `REGULAR` 50 · `RUIM` 0 |
| Histórico de acidentes (15%) | `SEM_ACIDENTES` 100 · `LEVES` 75 · `MODERADOS` 50 · `GRAVES` 0 |
| Histórico de manutenção (15%) | `COMPLETO` 100 · `BOM` 75 · `PARCIAL` 50 · `SEM_HISTORICO` 0 |
| Proprietários (10%) | 1 → 100 · 2 → 75 · 3 → 50 · 4 ou mais → 0 |
| Preço em relação à FIPE (10%) | ver abaixo |
| Quilometragem (5%) | ver abaixo |
| Ano do veículo (5%) | ver abaixo |

**Preço em relação à FIPE** (diferença percentual do valor anunciado, seção 3.7):

| Faixa | Rótulo | Pontos |
| --- | --- | --- |
| menor que −2% | Abaixo da FIPE (potencial oportunidade) | 100 |
| de −2% a +2% | Dentro da referência | 70 |
| mais que +2% até +10% | Acima da referência | 35 |
| mais que +10% | Muito acima da referência | 0 |

FIPE indisponível = sem avaliação. O valor desejado por negociação nunca entra.

**Quilometragem:** `kmPorAno = quilometragem ÷ max(1, anoAtual − ano)`.

| kmPorAno | Classificação | Pontos |
| --- | --- | --- |
| até 10.000 | Baixa para o ano | 100 |
| até 15.000 | Adequada | 75 |
| até 25.000 | Elevada | 50 |
| acima de 25.000 | Muito elevada | 0 |

**Ano do veículo:** proporcional entre os veículos da comparação:
`pontos = (ano − anoMaisAntigo) ÷ (anoMaisRecente − anoMaisAntigo) × 100`. Se todos têm o mesmo ano, todos recebem 100.

**Critério sem informação:** fica "sem avaliação" — não ganha bônus nem penalidade. A nota é calculada só com os
critérios avaliados, com os pesos deles renormalizados:

```
pesoEfetivo(c)  = peso(c) ÷ soma dos pesos dos critérios avaliados
contribuição(c) = pesoEfetivo(c) × pontos(c)          (a soma das contribuições é a nota, de 0 a 100)
nota            = soma das contribuições, arredondada em 2 casas (HALF_UP)
```

Sem nenhum critério avaliado, a nota é `null` e o veículo fica sem posição, no fim da lista.

**Pesos personalizados:** qualquer número maior ou igual a 0 por critério (pelo menos um maior que 0); o sistema
normaliza para somar 100% e devolve os pesos usados. Critério omitido = peso 0.

**Empates:** notas iguais (já arredondadas) têm a mesma posição e a próxima posição pula: 1º, 2º, 2º, 4º.

**Destaques (tipo 1):** menor valor anunciado, menor quilometragem, ano mais recente, melhor estado de
conservação, manutenção mais completa e ausência de acidentes (`SEM_ACIDENTES`). Só participam veículos com o dado
informado, e só há destaque com 2 ou mais veículos comparáveis naquele critério. Empate destaca todos.

## 4. Consulta FIPE (11.3)

- **Fonte:** API pública FIPE da Parallelum (`https://fipe.parallelum.com.br/api/v2`), sem chave. Fica atrás da
  interface `FipeClient`, então pode ser trocada sem mexer no resto.
- **Identificação:** marca por nome normalizado (sem acento, minúsculas); modelo escolhido entre os modelos da marca
  que contêm todas as palavras de `modelo` + `versao` do veículo, ficando o de nome mais curto. Se dois modelos empatam, ou
  nenhum serve, o resultado é "FIPE indisponível". O ano-modelo é o `ano` do veículo; o combustível escolhe entre as
  variantes do mesmo ano (gasolina/flex/etanol, diesel, elétrico). Sem correspondência confiável: nunca se estima valor.
- **Frequência:** a rotina confere uma vez por dia. Cada veículo só é consultado de novo se a última consulta tem
  mais de 7 dias (a FIPE muda uma vez por mês). Também consulta ao cadastrar e ao editar marca, modelo, versão ou ano.
- **Fonte fora do ar:** o cadastro/edição segue normalmente; o veículo mantém a última FIPE conhecida (ou fica "FIPE
  indisponível") e a consulta é tentada de novo na próxima rodada.
- **Igual à FIPE:** diferença em R$ exatamente zero. (A pontuação do Comparador usa as faixas da seção 3.)

## 5. Atualização automática de anúncios (11.4)

- **Frequência:** a cada 12 horas, com pausa de 2 segundos entre uma requisição e outra e timeout de 15 segundos.
- **Campos atualizados automaticamente:** apenas `valorAnunciado` e a disponibilidade do anúncio. O restante só muda
  pelo usuário.
- **Anúncio removido** (resposta 404/410, ou página que diz que o anúncio acabou): evento no histórico, campo
  `Anúncio`, de `Ativo` para `Removido`, origem `BOT`. O veículo não é excluído e o estado não muda. Se o anúncio voltar,
  o evento inverso é registrado.
- **Plataformas:** OLX (`olx.com.br`), Webmotors (`webmotors.com.br`) e iCarros (`icarros.com.br`). Outros sites
  retornam erro claro de "plataforma não suportada" e o usuário cadastra manualmente.

## 6. Estados no Comparador (11.5)

Veículos **Disponível** e **Em negociação** aparecem na seleção desde o início. **Vendido/Indisponível** e
**Descartado** só aparecem quando o usuário marca "mostrar vendidos, indisponíveis e descartados". Qualquer veículo
já escolhido pode ser comparado, e a API aceita todos os estados.

## 7. Histórico (11.6)

Eventos de histórico nunca são excluídos automaticamente. Excluir um veículo mantém os eventos dele, que passam a
mostrar a descrição do veículo gravada no momento do evento (ex.: "Honda Civic 2020").

## 8. Rotinas automáticas com o back-end desligado

O back-end só roda quando o usuário o liga. Cada rotina grava na tabela `execucao_rotina` quando rodou pela última
vez. Ao ligar (e depois a cada hora), o back-end confere: se passou do intervalo da rotina, roda logo em seguida.
Intervalos: FIPE 24 h; monitoramento de anúncios 12 h. Nada é "recuperado" além disso: uma rodada só, mesmo que o
computador tenha ficado desligado por vários dias.

## 9. Fotos

Ficam no disco do computador do usuário, na pasta `FOTOS_DIR` (padrão `backend/dados/fotos`, fora do Git). O banco guarda
só os metadados (nome do arquivo, tipo, tamanho e ordem). O back-end serve o arquivo em `GET /api/fotos/{id}`.
Aceitos: JPG, PNG e WebP, até 10 MB cada.
