-- Frequência fora do padrão (pedido do Alex, 17/12/2026); aplicada em produção em 17/12 pelo phpMyAdmin.
ALTER TABLE repetidoras ADD COLUMN IF NOT EXISTS fora_padrao VARCHAR(20) NULL, ADD COLUMN IF NOT EXISTS fora_padrao_motivo VARCHAR(200) NULL;
