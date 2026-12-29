-- Radioamadores que entraram ou saíram dos dados abertos da Anatel entre uma carga e a seguinte (pedido do Alex,
-- 16/12/2026: "coloque também no log, os novos radioamadores, indicativo, classe, nome, cidade e estado e os que
-- deram baixa, sempre que houver algum sincronismo"). Preenchida pelo scripts/anatel_navegador.js na carga semanal.
-- "novo" = indicativo pessoal que não estava na carga anterior; "baixa" = estava e sumiu. Tem o nome do titular
-- (dado pessoal autorizado pelo Alex para este log); CPF e Fistel nunca entram aqui.
CREATE TABLE IF NOT EXISTS radioamadores_eventos (
  id          INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
  tipo        ENUM('novo','baixa') NOT NULL,
  indicativo  VARCHAR(12)  NOT NULL,
  classe      CHAR(1)      NULL COMMENT 'A, B ou C (a melhor do indicativo)',
  nome        VARCHAR(200) NULL COMMENT 'dado pessoal (nome do titular na Anatel)',
  cidade      VARCHAR(80)  NULL,
  uf          VARCHAR(5)   NULL,
  carga       DATE         NOT NULL COMMENT 'data da carga da Anatel em que apareceu ou sumiu',
  criado_em   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_evento (tipo, indicativo, carga),
  KEY ix_evento_carga (carga)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
