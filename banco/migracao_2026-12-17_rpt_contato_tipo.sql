-- Itens 35 a 37 do backlog (Alex, 17/12/2026): RPT1/RPT2 do D-STAR, contato do responsável e tipo repetidora/hotspot.
-- Só acrescenta colunas; pode rodar mais de uma vez.
ALTER TABLE repetidoras
  ADD COLUMN IF NOT EXISTS tipo        ENUM('repetidora','hotspot') NOT NULL DEFAULT 'repetidora' COMMENT 'hotspot = pequeno alcance (item 37)',
  ADD COLUMN IF NOT EXISTS rpt1        CHAR(8)      NULL COMMENT 'D-STAR: indicativo + módulo no 8º caractere, ex. "PT2AAA B" (item 35)',
  ADD COLUMN IF NOT EXISTS rpt2        CHAR(8)      NULL COMMENT 'D-STAR: gateway, ex. "PT2AAA G"',
  ADD COLUMN IF NOT EXISTS contato     VARCHAR(120) NULL COMMENT 'e-mail ou telefone do responsável: só para quem entrou no app (item 36)',
  ADD COLUMN IF NOT EXISTS contato_obs VARCHAR(500) NULL COMMENT 'observação livre do responsável';
