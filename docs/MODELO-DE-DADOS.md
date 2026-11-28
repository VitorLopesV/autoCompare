# Modelo de dados

Banco PostgreSQL, criado pelas migrações Flyway em `backend/src/main/resources/db/migration`
(`V2__modelo_de_dados.sql`). Todas as tabelas têm `criado_em` e `atualizado_em`.

```mermaid
erDiagram
    VEICULO ||--o{ FOTO : "tem (apaga junto)"
    VEICULO |o--o{ EVENTO_HISTORICO : "gera (mantem ao excluir)"
    VEICULO |o--o{ REGISTRO_FINANCEIRO : "vinculado (opcional)"
    INSTITUICAO_FINANCEIRA |o--o{ REGISTRO_FINANCEIRO : "oferece"

    VEICULO {
        uuid id PK
        varchar marca
        varchar modelo
        int ano
        varchar cambio
        varchar combustivel
        int quilometragem
        varchar cor
        numeric valor_anunciado
        varchar vendedor
        varchar estado
        numeric valor_desejado
        varchar estado_conservacao
        varchar historico_manutencao
        varchar historico_acidentes
        int quantidade_proprietarios
        varchar documentacao
        jsonb campos_automaticos
        varchar anuncio_status
        numeric fipe_valor
        varchar fipe_mes_referencia
    }
    FOTO {
        uuid id PK
        uuid veiculo_id FK
        varchar arquivo
        varchar tipo_conteudo
        bigint tamanho_bytes
        int ordem
        varchar origem
    }
    EVENTO_HISTORICO {
        uuid id PK
        uuid veiculo_id FK "nulo se o veiculo foi excluido"
        varchar veiculo_descricao
        varchar campo
        text valor_anterior
        text novo_valor
        varchar origem "MANUAL ou BOT"
        timestamptz ocorrido_em
    }
    INSTITUICAO_FINANCEIRA {
        uuid id PK
        varchar nome
        varchar tipo
        text observacoes
    }
    REGISTRO_FINANCEIRO {
        uuid id PK
        varchar tipo "SIMULACAO ou PROPOSTA"
        uuid instituicao_id FK
        uuid veiculo_id FK
        numeric valor_veiculo
        numeric valor_entrada
        numeric valor_financiado "so proposta"
        numeric taxa_juros_mensal
        int quantidade_parcelas
        numeric valor_parcela "so proposta"
        varchar status "so proposta"
    }
    COMPARACAO_FINANCEIRA {
        uuid id PK
        varchar nome
        int quantidade_registros
        jsonb dados "copia dos valores"
    }
    COMPARACAO_VEICULOS {
        uuid id PK
        varchar nome
        varchar tipo "DESTAQUES ou PONTUACAO"
        jsonb veiculo_ids
        jsonb pesos
        jsonb dados "copia dos valores"
    }
    EXECUCAO_ROTINA {
        varchar nome PK
        timestamptz ultima_execucao
    }
```

## Regras que o modelo garante

- **Comparações salvas não têm chave estrangeira** para veículos nem registros: guardam uma cópia em `jsonb`.
  Excluir um veículo não apaga nenhuma comparação (`comparacao_veiculos`, `comparacao_financeira`).
- **Histórico sobrevive ao veículo:** `evento_historico.veiculo_id` vira `NULL` ao excluir o veículo e
  `veiculo_descricao` mantém "Marca Modelo Ano".
- **Fotos** guardam só metadados; o arquivo fica em `FOTOS_DIR`. Excluir o veículo apaga as linhas das fotos.
- **Registro financeiro:** simulação própria não tem `status`, `valor_financiado` nem `valor_parcela` (o sistema calcula
  na resposta). Proposta recebida exige esses três campos e a instituição; os valores nunca são recalculados.
  Excluir o veículo apenas desvincula o registro (`veiculo_id` fica `NULL`).
- **Origem dos dados:** `evento_historico.origem` (`MANUAL`/`BOT`), `foto.origem` e `veiculo.campos_automaticos`
  (nomes dos campos obtidos automaticamente; o resto foi cadastrado pelo usuário).
- **Informado x calculado:** valores calculados não são gravados, exceto a referência FIPE (`fipe_*`), que vem de fonte externa.
