-- Responsável com o nome do titular na Anatel e Fistel (pedido do Alex, 18/12/2026). CPF/CNPJ continuam fora.
ALTER TABLE repetidoras
  MODIFY responsavel VARCHAR(200) NULL COMMENT 'nome do titular na Anatel ou indicativo do responsável (só com login)',
  ADD COLUMN fistel VARCHAR(20) NULL COMMENT 'Fistel do titular na Anatel (só leitura, só com login)' AFTER responsavel;
