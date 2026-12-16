-- Gerado por scripts/json_para_sql.py; não editar à mão.
SET NAMES utf8mb4;
START TRANSACTION;
INSERT IGNORE INTO repetidoras (indicativo,rx_estacao,tx_estacao,satelite,potencia_w,altura_m,altitude_m,lat,lon,cidade,uf,modo,tom_tx,observacao,situacao,verificada_por,verificada_em) VALUES
('PY2KAB',434.8,439.8,0,NULL,NULL,NULL,-22.89,-46.8175,'Campinas','SP','FM',NULL,NULL,'desconhecida',NULL,NULL);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'carga inicial' FROM repetidoras r WHERE NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
UPDATE repetidoras r SET
  r.licenca_validade = (SELECT a.validade FROM anatel_radioamador a WHERE a.tipo_estacao = 'Repetidora'
    AND a.indicativo = r.indicativo AND a.uf_estacao = r.uf
    ORDER BY a.frequencias LIKE CONCAT('%', FORMAT(r.tx_estacao, 3, 'de_DE'), ' %') DESC, a.validade IS NULL, a.validade DESC LIMIT 1),
  r.licenciada_em = (SELECT a.primeiro_licenciamento FROM anatel_radioamador a WHERE a.tipo_estacao = 'Repetidora'
    AND a.indicativo = r.indicativo AND a.uf_estacao = r.uf
    ORDER BY a.frequencias LIKE CONCAT('%', FORMAT(r.tx_estacao, 3, 'de_DE'), ' %') DESC, a.validade IS NULL, a.validade DESC LIMIT 1)
WHERE r.removida = 0;
COMMIT;
