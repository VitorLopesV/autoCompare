# AutoCompare · front-end

React + TypeScript + Vite. Base do front-end (issue #11), construída sobre o design da issue #1.

## Rodar

```bash
npm install
npm run dev        # http://localhost:5173
```

Por padrão (`.env.development`) o app usa uma **API simulada no navegador** (`VITE_API_MOCK=true`): qualquer
e-mail válido com senha preenchida entra. Para usar o back-end de verdade, crie `.env.development.local` com
`VITE_API_MOCK=false`; as chamadas a `/api` vão para `http://localhost:8080` (mude com `VITE_API_PROXY`).

```bash
npm test           # testes (Vitest + Testing Library)
npm run lint       # ESLint
npm run build      # checagem de tipos + build de produção
```

## Estrutura

| Pasta | O que tem |
| --- | --- |
| `src/styles/ac.css` | CSS do design system, copiado do canvas de design (cores, tipografia, componentes, telas menores). |
| `src/styles/app.css` | Complementos do app: camada do modal, login, avisos, estados vazios. |
| `src/components/` | Componentes base: `Button`, `Field`/`TextInput`/`Select`/`TextArea`, `Badge`, `Modal`, `Segmented`/`Tabs`/`Chip`, `EmptyState`/`ErrorState`/`Skeleton`/`Alert`, `QueryState`, `Toaster`, `Icon`. |
| `src/components/Values.tsx` | `NotInformed`, `Value`, `CalculatedValue` (ƒx), `OriginTag` (`manual`/`bot`), `SourceHint` (por você / do anúncio). |
| `src/lib/format.ts` | Moeda (R$), números, km, %, datas e mês de referência FIPE. Valor ausente vira `null` → "Não informado". |
| `src/lib/api.ts` | Cliente HTTP: token, mensagens de erro em português, 401 encerra a sessão. |
| `src/lib/queryClient.ts` | TanStack Query com regras padrão de nova tentativa e avisos de erro. |
| `src/auth/` | Login, sessão e proteção das rotas. |
| `src/layout/` | Barra lateral (computador), trilho de ícones (tablet) e barra superior (celular). |
| `src/pages/` | Os três painéis: Veículos, Financeiro e Comparador (ainda vazios). |

## Contrato de autenticação assumido

Enquanto a #4 não define o contrato, o front espera:

- `POST /api/auth/login` `{ email, senha }` → `{ token, usuario: { id, nome, email } }`, ou 401
- `GET /api/auth/me` com `Authorization: Bearer <token>` → `{ id, nome, email }`, ou 401
- `POST /api/auth/logout` → 204

Se o back-end mudar isso, ajuste `src/auth/AuthContext.tsx` e `src/lib/mockApi.ts`.
