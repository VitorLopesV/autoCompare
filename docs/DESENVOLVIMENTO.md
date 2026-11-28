# Desenvolvimento do AutoCompare

## Como o projeto está montado

```
Navegador ──► Front-end (React)          publicado na Vercel, ou npm run dev em http://localhost:5173
                  │
                  ▼  http://localhost:8080/api
              Back-end (Java/Spring Boot) roda no seu computador
                  │
                  ▼
              PostgreSQL                  instalado no seu computador (porta 5432)
```

- **Sem login:** o app abre direto nos painéis.
- **O site publicado só funciona no computador onde o back-end está rodando.** Ele chama
  `http://localhost:8080`, ou seja, o próprio computador de quem abriu o site. Em outro aparelho o site abre,
  mas mostra "Servidor desligado".
- No Chrome e no Edge, na primeira vez, o navegador pode perguntar se o site pode acessar
  **dispositivos da rede local**. Responda **Permitir**: é assim que o site publicado alcança o back-end.

| Pasta | O que é |
| --- | --- |
| `frontend/` | React + TypeScript + Vite. Detalhes em [frontend/README.md](../frontend/README.md). |
| `backend/` | Java 21 + Spring Boot 4 + Flyway + PostgreSQL. |
| `backend/db/` | Script que cria o banco no PostgreSQL instalado. |
| `.github/workflows/ci.yml` | CI: lint, testes e build dos dois lados a cada pull request e push na main. |

## Primeira vez

Precisa ter instalado: **Java 21**, **Node 22**, **PostgreSQL** (já rodando como serviço do Windows) e,
para os testes do back-end, **Docker**.

1. **Criar o banco** (pede a senha do administrador `postgres`, a que você escolheu ao instalar o PostgreSQL):

   ```powershell
   powershell -ExecutionPolicy Bypass -File backend\db\criar-banco.ps1
   ```

   O script cria o usuário e o banco `autocompare`, gera uma senha para ele e grava em `backend\.env`
   (esse arquivo não vai para o Git). Pode rodar de novo sem problema.

2. **Ligar o back-end:**

   ```powershell
   cd backend
   .\mvnw spring-boot:run
   ```

   Pronto quando aparecer `Started AutocompareBackendApplication`. Teste em
   <http://localhost:8080/api/health> — deve mostrar `{"banco":"ok","status":"ok"}`.
   As tabelas são criadas sozinhas pelo Flyway ao ligar.

3. **Ligar o front-end** (em outro terminal):

   ```powershell
   cd frontend
   npm install
   npm run dev
   ```

   Abra <http://localhost:5173>. A barra lateral mostra "Servidor conectado".

## Dia a dia

- Back-end: `cd backend; .\mvnw spring-boot:run`
- Front-end: `cd frontend; npm run dev` — ou use o site publicado na Vercel com o back-end ligado.

## Testes e formatação

```powershell
cd frontend; npm test; npm run lint; npm run build
cd backend;  .\mvnw verify          # testes (sobe um PostgreSQL no Docker) + conferência de formatação
cd backend;  .\mvnw spotless:apply  # formata o código Java
```

## Configuração

Back-end (`backend\.env`, modelo em `backend\.env.example`):

| Variável | Padrão | Para que serve |
| --- | --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/autocompare` | Endereço do banco |
| `DB_USER` | `autocompare` | Usuário do banco |
| `DB_PASSWORD` | — | Senha do banco (o script gera) |
| `CORS_ORIGINS` | `http://localhost:5173,http://127.0.0.1:5173` | Sites que podem chamar a API. **Acrescente o endereço da Vercel.** |
| `PORT` | `8080` | Porta do back-end |

Front-end:

| Variável | Onde | Valor |
| --- | --- | --- |
| `VITE_API_URL` | `frontend/.env.production` (build da Vercel) | `http://localhost:8080/api` |
| `VITE_API_PROXY` | ambiente do `npm run dev` (opcional) | para onde o Vite repassa `/api` (padrão `http://localhost:8080`) |

## Publicar o front-end na Vercel (uma vez)

1. Em <https://vercel.com/new>, importe o repositório **VitorLopesV/autoCompare**.
2. Em **Root Directory**, escolha **`frontend`**. O resto já vem do `frontend/vercel.json`.
3. Clique em **Deploy**. A partir daí, cada envio para a `main` publica sozinho.
4. Copie o endereço do site (ex.: `https://autocompare-xxxx.vercel.app`) e acrescente em `CORS_ORIGINS`
   no `backend\.env`, separado por vírgula. Religue o back-end.

## Banco de dados

- Toda mudança no banco é uma migração nova em `backend/src/main/resources/db/migration`,
  com o nome `V<número>__<descricao>.sql` (ex.: `V2__veiculos.sql`). Nunca edite uma migração que já rodou.
- O Hibernate só confere o esquema (`ddl-auto: validate`); quem cria as tabelas é o Flyway.

## Convenções (valem para todas as issues)

### Back-end

- Pacote base `br.com.autocompare`, um pacote por módulo: `veiculo`, `historico`, `fipe`, `importacao`,
  `financeiro`, `comparador`, `config`, `comum`. Dentro de cada um: `*Controller`, `*Service`, `*Repository`,
  entidades e DTOs (`record`).
- Toda a API fica sob `/api`, em JSON, com nomes em português e `camelCase`
  (ex.: `valorAnunciado`, `criadoEm`). Recursos no plural: `/api/veiculos`, `/api/instituicoes`.
- IDs são UUID. Datas em ISO 8601 com fuso (`2026-11-28T14:32:00-03:00`); mês de referência FIPE como `2026-11`.
- Dinheiro é `BigDecimal` no Java e `NUMERIC(14,2)` no banco; taxas em `NUMERIC(9,6)` (ex.: `1.490000` = 1,49% a.m.).
- Campo sem informação vai como `null` na resposta — nunca `0`, `""` ou um valor estimado.
- Valores calculados pelo sistema vêm separados dos informados (ex.: objeto `calculado: {...}`), para a tela
  marcar com ƒx.
- Origem de cada alteração: `"MANUAL"` ou `"BOT"`. Origem de cada dado: `"USUARIO"` ou `"AUTOMATICO"`.
- Listas paginadas usam `?page=0&size=20&sort=campo,desc` e devolvem
  `{ "itens": [...], "pagina": 0, "tamanho": 20, "total": 57 }`.
- Erros sempre no formato `{ "message": "texto para a tela", "fields": { "campo": "mensagem" } }`
  (`fields` só em erro de validação, status 400). 404 para recurso inexistente, 409 para conflito.
- Rotinas agendadas (`@Scheduled`) só rodam enquanto o back-end está ligado. Ao ligar, cada rotina confere
  quando rodou pela última vez e, se passou do prazo, roda logo em seguida.
- Arquivos (fotos) ficam no disco, na pasta `FOTOS_DIR` (padrão `backend/dados/fotos`, fora do Git), e são
  servidos pelo back-end em `/api/fotos/{id}`.
- Toda issue de back-end entrega testes: unitários para regras e cálculos, e de integração
  (`@SpringBootTest` + Testcontainers) para endpoints e banco.

### Front-end

- Reaproveite os componentes de `frontend/src/components` (botões, campos, modais, `QueryState`,
  `NotInformed`, `CalculatedValue`, `OriginTag`, `SourceHint`) e as funções de `src/lib/format.ts`.
- Chamadas à API só por `src/lib/api.ts` + TanStack Query. Chaves de consulta por módulo:
  `['veiculos', filtros]`, `['veiculo', id]`, `['historico', filtros]`, `['financeiro', filtros]`...
- Cada painel fica em `src/pages/<Painel>/`, com seus componentes e hooks (`useVeiculos`, `useSalvarVeiculo`...).
- Telas seguem o canvas de design da issue #1 (cores e componentes já estão em `src/styles/ac.css`).
- Toda issue de front-end entrega testes com Vitest + Testing Library, simulando a API com `vi.stubGlobal('fetch', ...)`.

### Pronto quer dizer

- Critérios de aceitação da issue atendidos.
- `cd frontend; npm run lint; npm test; npm run build` e `cd backend; .\mvnw verify` passando (o CI confere).
- Conferido rodando: back-end ligado no banco local e front-end abrindo a tela.
- Documentação atualizada quando muda algo de configuração ou de como rodar.
