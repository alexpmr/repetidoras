-- Tira a coluna codigo (id interno do app, ex.: PT2DIG-000): no banco fica só o indicativo (pedido do Alex, 14/12).
-- A unicidade passa a ser indicativo + frequências + UF + cidade; a referência das outras tabelas é o id numérico.
-- Apaga antes as linhas de carga já marcadas como removidas (duplicatas juntadas em 14/12; o app ainda não sincronizava),
-- que colidiriam com a nova chave. historico/verificacoes delas saem por ON DELETE CASCADE.
DELETE FROM repetidoras WHERE removida = 1 AND criado_por IS NULL;
ALTER TABLE repetidoras
  DROP INDEX uk_estacao,
  DROP COLUMN codigo,
  ADD UNIQUE KEY uk_estacao (indicativo, tx_estacao, rx_estacao, uf, cidade);
