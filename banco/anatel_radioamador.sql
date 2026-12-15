-- Estações de radioamador licenciadas na Anatel, com todas as colunas dos dados abertos (pedido do Alex, 15/12).
-- Tem dados pessoais (nome do titular, CPF mascarado, Fistel): ficam SÓ no banco do servidor. Nunca em arquivo
-- do repositório, nem em resposta da API ou do app, até o Alex decidir um uso. A carga é feita pelo navegador
-- (scripts/anatel_navegador.js), que baixa o zip da Anatel e envia direto ao phpMyAdmin, sem passar pelo repositório.
CREATE TABLE IF NOT EXISTS anatel_radioamador (
  id                     INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
  tipo_identificacao     VARCHAR(10)  NULL COMMENT 'CPF ou CNPJ',
  cpf_cnpj_mascarado     VARCHAR(20)  NULL COMMENT 'dado pessoal',
  nome_entidade          VARCHAR(200) NULL COMMENT 'dado pessoal (nome do titular)',
  fistel                 VARCHAR(20)  NULL COMMENT 'dado pessoal',
  servico                VARCHAR(30)  NULL,
  indicativo             VARCHAR(12)  NOT NULL,
  numero_estacao         VARCHAR(20)  NULL,
  uf_entidade            VARCHAR(5)   NULL,
  coer                   VARCHAR(20)  NULL COMMENT 'classe: Classe A, B ou C',
  nome_estacao           VARCHAR(100) NULL,
  tipo_estacao           VARCHAR(40)  NULL,
  frequencias            VARCHAR(300) NULL,
  municipio_estacao      VARCHAR(80)  NULL,
  uf_estacao             VARCHAR(5)   NULL,
  primeiro_licenciamento DATE         NULL,
  ultimo_licenciamento   DATE         NULL,
  validade               DATE         NULL,
  status_validade        VARCHAR(20)  NULL COMMENT 'Ativa, Vencida ou NULL (N/I)',
  atualizado_em          DATE         NOT NULL COMMENT 'data da carga',
  KEY ix_anatel_indicativo (indicativo),
  KEY ix_anatel_tipo (indicativo, tipo_estacao)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
