# AutoCompare · front-end

React + TypeScript + Vite. Base do front-end (issue #11), construída sobre o design da issue #1.

## Rodar

```bash
npm install
npm run dev        # http://localhost:5173
```

O app não tem login: abre direto no painel Veículos. Em desenvolvimento, as chamadas a `/api` vão para o
back-end em `http://localhost:8080` (mude com `VITE_API_PROXY`). No site publicado na Vercel, o build usa
`VITE_API_URL` de `.env.production` (`http://localhost:8080/api`): o back-end roda no computador de quem usa.
A barra lateral mostra se o servidor está ligado; se não estiver, uma faixa explica como ligar.

Como rodar tudo junto (banco, back-end e front-end): [docs/DESENVOLVIMENTO.md](../docs/DESENVOLVIMENTO.md).

```bash
npm test           # testes (Vitest + Testing Library)
npm run lint       # ESLint
npm run build      # checagem de tipos + build de produção
```

## Estrutura

| Pasta                       | O que tem                                                                                                                                                                                        |
| --------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `src/styles/ac.css`         | CSS do design system, copiado do canvas de design (cores, tipografia, componentes, telas menores).                                                                                               |
| `src/styles/app.css`        | Complementos do app: camada do modal, avisos, estados vazios.                                                                                                                                    |
| `src/components/`           | Componentes base: `Button`, `Field`/`TextInput`/`Select`/`TextArea`, `Badge`, `Modal`, `Segmented`/`Tabs`/`Chip`, `EmptyState`/`ErrorState`/`Skeleton`/`Alert`, `QueryState`, `Toaster`, `Icon`. |
| `src/components/Values.tsx` | `NotInformed`, `Value`, `CalculatedValue` (ƒx), `OriginTag` (`manual`/`bot`), `SourceHint` (por você / do anúncio).                                                                              |
| `src/lib/format.ts`         | Moeda (R$), números, km, %, datas e mês de referência FIPE. Valor ausente vira `null` → "Não informado".                                                                                         |
| `src/lib/api.ts`            | Cliente HTTP com mensagens de erro em português.                                                                                                                                                 |
| `src/lib/queryClient.ts`    | TanStack Query com regras padrão de nova tentativa e avisos de erro.                                                                                                                             |
| `src/layout/`               | Barra lateral (computador), trilho de ícones (tablet) e barra superior (celular).                                                                                                                |
| `src/pages/`                | Os três painéis: Veículos, Financeiro e Comparador (ainda vazios).                                                                                                                               |
