-- 15/12: itens 18 a 21 do backlog (licença da Anatel, repetidora nova, consulta de indicativo).
SET NAMES utf8mb4;
ALTER TABLE repetidoras
  ADD COLUMN licenca_validade DATE NULL COMMENT 'validade da licença na Anatel; NULL = não achada' AFTER removida,
  ADD COLUMN licenciada_em DATE NULL COMMENT 'primeiro licenciamento na Anatel (repetidora nova)' AFTER licenca_validade;
-- Consultas de indicativo (callbook.php): limite por conta por dia
CREATE TABLE IF NOT EXISTS consultas_indicativo (
  id          INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
  conta       VARCHAR(12)  NOT NULL,
  consultado  VARCHAR(12)  NOT NULL,
  criado_em   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY ix_cons_conta (conta, criado_em)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE INDEX ix_anatel_tipo ON anatel_radioamador (indicativo, tipo_estacao);
-- Licença da Anatel de cada repetidora (itens 18 e 19 do backlog, 15/12): validade e data do primeiro licenciamento
-- da estação tipo "Repetidora" de mesmo indicativo e UF em anatel_radioamador, preferindo a que lista a frequência
-- de saída. Sem estação na Anatel fica NULL. Só muda quando o valor muda, e aí o atualizado_em avança e o app recebe
-- no incremental. Roda no fim da carga diária (json_para_sql.py) e da carga semanal da Anatel (anatel_navegador.js).
UPDATE repetidoras r SET
  r.licenca_validade = (SELECT a.validade FROM anatel_radioamador a WHERE a.tipo_estacao = 'Repetidora'
    AND a.indicativo = r.indicativo AND a.uf_estacao = r.uf
    ORDER BY a.frequencias LIKE CONCAT('%', FORMAT(r.tx_estacao, 3, 'de_DE'), ' %') DESC, a.validade IS NULL, a.validade DESC LIMIT 1),
  r.licenciada_em = (SELECT a.primeiro_licenciamento FROM anatel_radioamador a WHERE a.tipo_estacao = 'Repetidora'
    AND a.indicativo = r.indicativo AND a.uf_estacao = r.uf
    ORDER BY a.frequencias LIKE CONCAT('%', FORMAT(r.tx_estacao, 3, 'de_DE'), ' %') DESC, a.validade IS NULL, a.validade DESC LIMIT 1)
WHERE r.removida = 0;
