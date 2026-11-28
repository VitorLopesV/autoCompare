-- Modelo de dados inicial do AutoCompare (issue #4).
-- IDs UUID, dinheiro NUMERIC(14,2), taxas NUMERIC(9,6), datas TIMESTAMPTZ, enums como VARCHAR com CHECK.

CREATE TABLE veiculo (
    id                        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    marca                     VARCHAR(80)   NOT NULL,
    modelo                    VARCHAR(120)  NOT NULL,
    versao                    VARCHAR(120),
    ano                       INTEGER       NOT NULL CHECK (ano BETWEEN 1900 AND 2100),
    cambio                    VARCHAR(20)   NOT NULL CHECK (cambio IN ('MANUAL', 'AUTOMATICO', 'CVT', 'AUTOMATIZADO')),
    combustivel               VARCHAR(20)   NOT NULL CHECK (combustivel IN
                                  ('GASOLINA', 'ETANOL', 'FLEX', 'DIESEL', 'ELETRICO', 'HIBRIDO', 'GNV')),
    quilometragem             INTEGER       NOT NULL CHECK (quilometragem >= 0),
    cor                       VARCHAR(40)   NOT NULL,
    valor_anunciado           NUMERIC(14,2) NOT NULL CHECK (valor_anunciado > 0),
    vendedor                  VARCHAR(160)  NOT NULL,
    estado                    VARCHAR(30)   NOT NULL DEFAULT 'DISPONIVEL' CHECK (estado IN
                                  ('DISPONIVEL', 'EM_NEGOCIACAO', 'VENDIDO_INDISPONIVEL', 'DESCARTADO')),
    link_anuncio              VARCHAR(1000),
    valor_desejado            NUMERIC(14,2) CHECK (valor_desejado IS NULL OR valor_desejado > 0),
    localizacao               VARCHAR(160),
    estado_conservacao        VARCHAR(20) CHECK (estado_conservacao IN ('EXCELENTE', 'BOM', 'REGULAR', 'RUIM')),
    historico_manutencao      VARCHAR(20) CHECK (historico_manutencao IN
                                  ('COMPLETO', 'BOM', 'PARCIAL', 'SEM_HISTORICO')),
    historico_acidentes       VARCHAR(20) CHECK (historico_acidentes IN
                                  ('SEM_ACIDENTES', 'LEVES', 'MODERADOS', 'GRAVES')),
    quantidade_proprietarios  INTEGER CHECK (quantidade_proprietarios IS NULL OR quantidade_proprietarios >= 1),
    documentacao              VARCHAR(20) CHECK (documentacao IN ('REGULAR', 'COM_PENDENCIAS', 'IRREGULAR')),
    observacoes               TEXT,
    -- Nomes dos campos que vieram da importação por link (origem AUTOMATICO); os demais são do usuário.
    campos_automaticos        JSONB         NOT NULL DEFAULT '[]'::jsonb,
    -- Monitoramento do anúncio: NULL = nunca verificado.
    anuncio_status            VARCHAR(10) CHECK (anuncio_status IN ('ATIVO', 'REMOVIDO')),
    -- Referência FIPE (fipe_valor NULL com fipe_consultado_em preenchido = "FIPE indisponível").
    fipe_valor                NUMERIC(14,2),
    fipe_mes_referencia       VARCHAR(7),
    fipe_consultado_em        TIMESTAMPTZ,
    criado_em                 TIMESTAMPTZ   NOT NULL DEFAULT now(),
    atualizado_em             TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX idx_veiculo_estado ON veiculo (estado);
CREATE INDEX idx_veiculo_marca_modelo ON veiculo (lower(marca), lower(modelo));

CREATE TABLE foto (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    veiculo_id     UUID         NOT NULL REFERENCES veiculo (id) ON DELETE CASCADE,
    nome_original  VARCHAR(255) NOT NULL,
    arquivo        VARCHAR(255) NOT NULL,
    tipo_conteudo  VARCHAR(50)  NOT NULL CHECK (tipo_conteudo IN ('image/jpeg', 'image/png', 'image/webp')),
    tamanho_bytes  BIGINT       NOT NULL CHECK (tamanho_bytes > 0),
    ordem          INTEGER      NOT NULL DEFAULT 0,
    origem         VARCHAR(12)  NOT NULL DEFAULT 'USUARIO' CHECK (origem IN ('USUARIO', 'AUTOMATICO')),
    criado_em      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_foto_veiculo ON foto (veiculo_id, ordem);

-- O histórico sobrevive à exclusão do veículo (veiculo_descricao guarda "Marca Modelo Ano").
CREATE TABLE evento_historico (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    veiculo_id         UUID REFERENCES veiculo (id) ON DELETE SET NULL,
    veiculo_descricao  VARCHAR(255) NOT NULL,
    campo              VARCHAR(80)  NOT NULL,
    valor_anterior     TEXT,
    novo_valor         TEXT,
    origem             VARCHAR(10)  NOT NULL CHECK (origem IN ('MANUAL', 'BOT')),
    ocorrido_em        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    criado_em          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em      TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_historico_veiculo ON evento_historico (veiculo_id, ocorrido_em DESC);
CREATE INDEX idx_historico_data ON evento_historico (ocorrido_em DESC);

CREATE TABLE instituicao_financeira (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nome           VARCHAR(160) NOT NULL,
    tipo           VARCHAR(80),
    observacoes    TEXT,
    criado_em      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Simulação própria: valor_financiado e valor_parcela ficam NULL (o sistema calcula na resposta).
-- Proposta recebida: valor_financiado e valor_parcela são os informados e nunca são recalculados.
CREATE TABLE registro_financeiro (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tipo                VARCHAR(10)   NOT NULL CHECK (tipo IN ('SIMULACAO', 'PROPOSTA')),
    instituicao_id      UUID REFERENCES instituicao_financeira (id),
    veiculo_id          UUID REFERENCES veiculo (id) ON DELETE SET NULL,
    valor_veiculo       NUMERIC(14,2) NOT NULL CHECK (valor_veiculo > 0),
    valor_entrada       NUMERIC(14,2) NOT NULL CHECK (valor_entrada >= 0),
    valor_financiado    NUMERIC(14,2) CHECK (valor_financiado IS NULL OR valor_financiado > 0),
    taxa_juros_mensal   NUMERIC(9,6)  CHECK (taxa_juros_mensal IS NULL OR taxa_juros_mensal >= 0),
    quantidade_parcelas INTEGER       NOT NULL CHECK (quantidade_parcelas > 0),
    valor_parcela       NUMERIC(14,2) CHECK (valor_parcela IS NULL OR valor_parcela > 0),
    status              VARCHAR(12) CHECK (status IN ('EM_ANALISE', 'APROVADA', 'RECUSADA')),
    observacoes         TEXT,
    criado_em           TIMESTAMPTZ   NOT NULL DEFAULT now(),
    atualizado_em       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_registro_simulacao CHECK (
        tipo <> 'SIMULACAO' OR (taxa_juros_mensal IS NOT NULL AND status IS NULL
                                AND valor_financiado IS NULL AND valor_parcela IS NULL)),
    CONSTRAINT ck_registro_proposta CHECK (
        tipo <> 'PROPOSTA' OR (valor_financiado IS NOT NULL AND valor_parcela IS NOT NULL
                               AND instituicao_id IS NOT NULL AND status IS NOT NULL))
);
CREATE INDEX idx_registro_criado ON registro_financeiro (criado_em DESC);
CREATE INDEX idx_registro_veiculo ON registro_financeiro (veiculo_id);

-- Comparações salvas guardam uma cópia dos dados do momento em jsonb e NÃO têm chave estrangeira
-- para veículos/registros: excluir um veículo não apaga comparações salvas.
CREATE TABLE comparacao_financeira (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nome                 VARCHAR(160) NOT NULL,
    quantidade_registros INTEGER      NOT NULL CHECK (quantidade_registros >= 2),
    dados                JSONB        NOT NULL,
    criado_em            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em        TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE comparacao_veiculos (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nome           VARCHAR(160) NOT NULL,
    tipo           VARCHAR(12)  NOT NULL CHECK (tipo IN ('DESTAQUES', 'PONTUACAO')),
    veiculo_ids    JSONB        NOT NULL,
    pesos          JSONB,
    dados          JSONB        NOT NULL,
    criado_em      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Quando cada rotina automática rodou pela última vez (o back-end só roda ligado; ver docs/DECISOES.md).
CREATE TABLE execucao_rotina (
    nome            VARCHAR(60) PRIMARY KEY,
    ultima_execucao TIMESTAMPTZ NOT NULL,
    criado_em       TIMESTAMPTZ NOT NULL DEFAULT now(),
    atualizado_em   TIMESTAMPTZ NOT NULL DEFAULT now()
);
