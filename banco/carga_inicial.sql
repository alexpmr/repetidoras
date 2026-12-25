-- Gerado por scripts/json_para_sql.py; não editar à mão.
SET NAMES utf8mb4;
START TRANSACTION;
INSERT IGNORE INTO repetidoras (indicativo,rx_estacao,tx_estacao,satelite,potencia_w,altura_m,altitude_m,lat,lon,cidade,uf,modo,tom_tx,observacao,situacao,verificada_por,verificada_em,rpt1,rpt2) VALUES
('PP1ODD',146.09,146.69,0,35.0,30.0,784.0,-21.086972,-41.51125,'Mimoso do Sul','ES','FM',NULL,NULL,'desconhecida',NULL,NULL,NULL,NULL),
('PP1MQI',144.77,145.37,0,35.0,20.0,623.0,-20.9541,-41.368867,'Muqui','ES','FM',NULL,NULL,'desconhecida',NULL,NULL,NULL,NULL),
('PY2KOM',434.975,439.975,0,40.0,25.0,690.0,-22.211564,-49.653678,'Garça','SP','FM',77.0,NULL,'desconhecida',NULL,NULL,NULL,NULL),
('PR2FBI',434.5,439.5,0,25.0,40.0,680.0,-22.895111,-47.056389,'Campinas','SP','FM',NULL,NULL,'desconhecida',NULL,NULL,NULL,NULL),
('PR2FBI',147.6,147.0,0,30.0,40.0,680.0,-22.895111,-47.056389,'Campinas','SP','FM',NULL,NULL,'desconhecida',NULL,NULL,NULL,NULL),
('PY2KOV',146.37,146.97,0,40.0,25.0,690.0,-22.211564,-49.653678,'Garça','SP','FM',NULL,NULL,'desconhecida',NULL,NULL,NULL,NULL),
('PY2PNA',146.09,146.69,0,NULL,NULL,NULL,-21.4584,-49.9509,'Avanhandava','SP','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'carga inicial' FROM repetidoras r WHERE r.indicativo='PP1ODD' AND r.tx_estacao=146.69 AND r.rx_estacao=146.09 AND r.uf='ES' AND r.cidade='Mimoso do Sul' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'carga inicial' FROM repetidoras r WHERE r.indicativo='PP1MQI' AND r.tx_estacao=145.37 AND r.rx_estacao=144.77 AND r.uf='ES' AND r.cidade='Muqui' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'carga inicial' FROM repetidoras r WHERE r.indicativo='PY2KOM' AND r.tx_estacao=439.975 AND r.rx_estacao=434.975 AND r.uf='SP' AND r.cidade='Garça' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'carga inicial' FROM repetidoras r WHERE r.indicativo='PR2FBI' AND r.tx_estacao=439.5 AND r.rx_estacao=434.5 AND r.uf='SP' AND r.cidade='Campinas' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'carga inicial' FROM repetidoras r WHERE r.indicativo='PR2FBI' AND r.tx_estacao=147.0 AND r.rx_estacao=147.6 AND r.uf='SP' AND r.cidade='Campinas' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'carga inicial' FROM repetidoras r WHERE r.indicativo='PY2KOV' AND r.tx_estacao=146.97 AND r.rx_estacao=146.37 AND r.uf='SP' AND r.cidade='Garça' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PY2PNA' AND r.tx_estacao=146.69 AND r.rx_estacao=146.09 AND r.uf='SP' AND r.cidade='Avanhandava' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'carga inicial' FROM repetidoras r WHERE NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
SET @rid = (SELECT id FROM repetidoras WHERE removida = 0 AND uf = 'DF' AND ABS(tx_estacao - 145.29) < 0.0005 AND ('PT2GDX' = '' OR indicativo = 'PT2GDX') ORDER BY indicativo = 'PT2GDX' DESC, id LIMIT 1);
INSERT IGNORE INTO usuarios (indicativo) VALUES ('PT2VHF');
INSERT INTO verificacoes (repetidora_id, indicativo, resultado, comentario, criado_em) SELECT @rid, 'PT2VHF', 'no_ar', 'LABRE-DF', '2026-12-14' FROM DUAL WHERE @rid IS NOT NULL AND NOT EXISTS (SELECT 1 FROM verificacoes v WHERE v.repetidora_id = @rid AND v.indicativo = 'PT2VHF' AND DATE(v.criado_em) = '2026-12-14');
UPDATE repetidoras SET situacao = 'no_ar', verificada_em = '2026-12-14', verificada_por = 'PT2VHF', atualizado_em = NOW(3) WHERE id = @rid AND COALESCE(verificada_em, '1970-01-01') < '2026-12-14';
SET @rid = (SELECT id FROM repetidoras WHERE removida = 0 AND uf = 'DF' AND ABS(tx_estacao - 146.81) < 0.0005 AND ('PT2CRA' = '' OR indicativo = 'PT2CRA') ORDER BY indicativo = 'PT2CRA' DESC, id LIMIT 1);
INSERT IGNORE INTO usuarios (indicativo) VALUES ('PT2APO');
INSERT INTO verificacoes (repetidora_id, indicativo, resultado, comentario, criado_em) SELECT @rid, 'PT2APO', 'no_ar', 'LABRE-DF', '2026-12-15' FROM DUAL WHERE @rid IS NOT NULL AND NOT EXISTS (SELECT 1 FROM verificacoes v WHERE v.repetidora_id = @rid AND v.indicativo = 'PT2APO' AND DATE(v.criado_em) = '2026-12-15');
UPDATE repetidoras SET situacao = 'no_ar', verificada_em = '2026-12-15', verificada_por = 'PT2APO', atualizado_em = NOW(3) WHERE id = @rid AND COALESCE(verificada_em, '1970-01-01') < '2026-12-15';
SET @rid = (SELECT id FROM repetidoras WHERE removida = 0 AND uf = 'DF' AND ABS(tx_estacao - 146.83) < 0.0005 AND ('PT2GPF' = '' OR indicativo = 'PT2GPF') ORDER BY indicativo = 'PT2GPF' DESC, id LIMIT 1);
INSERT IGNORE INTO usuarios (indicativo) VALUES ('PP2DX');
INSERT INTO verificacoes (repetidora_id, indicativo, resultado, comentario, criado_em) SELECT @rid, 'PP2DX', 'no_ar', 'LABRE-DF', '2026-12-13' FROM DUAL WHERE @rid IS NOT NULL AND NOT EXISTS (SELECT 1 FROM verificacoes v WHERE v.repetidora_id = @rid AND v.indicativo = 'PP2DX' AND DATE(v.criado_em) = '2026-12-13');
UPDATE repetidoras SET situacao = 'no_ar', verificada_em = '2026-12-13', verificada_por = 'PP2DX', atualizado_em = NOW(3) WHERE id = @rid AND COALESCE(verificada_em, '1970-01-01') < '2026-12-13';
SET @rid = (SELECT id FROM repetidoras WHERE removida = 0 AND uf = 'DF' AND ABS(tx_estacao - 146.95) < 0.0005 AND ('PT2AAT' = '' OR indicativo = 'PT2AAT') ORDER BY indicativo = 'PT2AAT' DESC, id LIMIT 1);
INSERT IGNORE INTO usuarios (indicativo) VALUES ('PT2PAG');
INSERT INTO verificacoes (repetidora_id, indicativo, resultado, comentario, criado_em) SELECT @rid, 'PT2PAG', 'no_ar', 'LABRE-DF', '2026-12-10' FROM DUAL WHERE @rid IS NOT NULL AND NOT EXISTS (SELECT 1 FROM verificacoes v WHERE v.repetidora_id = @rid AND v.indicativo = 'PT2PAG' AND DATE(v.criado_em) = '2026-12-10');
UPDATE repetidoras SET situacao = 'no_ar', verificada_em = '2026-12-10', verificada_por = 'PT2PAG', atualizado_em = NOW(3) WHERE id = @rid AND COALESCE(verificada_em, '1970-01-01') < '2026-12-10';
SET @rid = (SELECT id FROM repetidoras WHERE removida = 0 AND uf = 'DF' AND ABS(tx_estacao - 147.33) < 0.0005 AND ('' = '' OR indicativo = '') ORDER BY indicativo = '' DESC, id LIMIT 1);
INSERT IGNORE INTO usuarios (indicativo) VALUES ('PP2DX');
INSERT INTO verificacoes (repetidora_id, indicativo, resultado, comentario, criado_em) SELECT @rid, 'PP2DX', 'no_ar', 'LABRE-DF', '2026-12-15' FROM DUAL WHERE @rid IS NOT NULL AND NOT EXISTS (SELECT 1 FROM verificacoes v WHERE v.repetidora_id = @rid AND v.indicativo = 'PP2DX' AND DATE(v.criado_em) = '2026-12-15');
UPDATE repetidoras SET situacao = 'no_ar', verificada_em = '2026-12-15', verificada_por = 'PP2DX', atualizado_em = NOW(3) WHERE id = @rid AND COALESCE(verificada_em, '1970-01-01') < '2026-12-15';
SET @rid = (SELECT id FROM repetidoras WHERE removida = 0 AND uf = 'DF' AND ABS(tx_estacao - 439.975) < 0.0005 AND ('PT2GDX' = '' OR indicativo = 'PT2GDX') ORDER BY indicativo = 'PT2GDX' DESC, id LIMIT 1);
INSERT IGNORE INTO usuarios (indicativo) VALUES ('PT2PAG');
INSERT INTO verificacoes (repetidora_id, indicativo, resultado, comentario, criado_em) SELECT @rid, 'PT2PAG', 'no_ar', 'LABRE-DF', '2026-12-10' FROM DUAL WHERE @rid IS NOT NULL AND NOT EXISTS (SELECT 1 FROM verificacoes v WHERE v.repetidora_id = @rid AND v.indicativo = 'PT2PAG' AND DATE(v.criado_em) = '2026-12-10');
UPDATE repetidoras SET situacao = 'no_ar', verificada_em = '2026-12-10', verificada_por = 'PT2PAG', atualizado_em = NOW(3) WHERE id = @rid AND COALESCE(verificada_em, '1970-01-01') < '2026-12-10';
SET @rid = (SELECT id FROM repetidoras WHERE removida = 0 AND uf = 'GO' AND ABS(tx_estacao - 145.23) < 0.0005 AND ('PP2RX' = '' OR indicativo = 'PP2RX') ORDER BY indicativo = 'PP2RX' DESC, id LIMIT 1);
INSERT IGNORE INTO usuarios (indicativo) VALUES ('PP2EL');
INSERT INTO verificacoes (repetidora_id, indicativo, resultado, comentario, criado_em) SELECT @rid, 'PP2EL', 'no_ar', 'LABRE-DF', '2026-12-08' FROM DUAL WHERE @rid IS NOT NULL AND NOT EXISTS (SELECT 1 FROM verificacoes v WHERE v.repetidora_id = @rid AND v.indicativo = 'PP2EL' AND DATE(v.criado_em) = '2026-12-08');
UPDATE repetidoras SET situacao = 'no_ar', verificada_em = '2026-12-08', verificada_por = 'PP2EL', atualizado_em = NOW(3) WHERE id = @rid AND COALESCE(verificada_em, '1970-01-01') < '2026-12-08';
SET @rid = (SELECT id FROM repetidoras WHERE removida = 0 AND uf = 'GO' AND ABS(tx_estacao - 145.49) < 0.0005 AND ('PP2CLK' = '' OR indicativo = 'PP2CLK') ORDER BY indicativo = 'PP2CLK' DESC, id LIMIT 1);
INSERT IGNORE INTO usuarios (indicativo) VALUES ('PT2CFA');
INSERT INTO verificacoes (repetidora_id, indicativo, resultado, comentario, criado_em) SELECT @rid, 'PT2CFA', 'no_ar', 'LABRE-DF', '2026-11-26' FROM DUAL WHERE @rid IS NOT NULL AND NOT EXISTS (SELECT 1 FROM verificacoes v WHERE v.repetidora_id = @rid AND v.indicativo = 'PT2CFA' AND DATE(v.criado_em) = '2026-11-26');
UPDATE repetidoras SET situacao = 'no_ar', verificada_em = '2026-11-26', verificada_por = 'PT2CFA', atualizado_em = NOW(3) WHERE id = @rid AND COALESCE(verificada_em, '1970-01-01') < '2026-11-26';
SET @rid = (SELECT id FROM repetidoras WHERE removida = 0 AND uf = 'GO' AND ABS(tx_estacao - 146.67) < 0.0005 AND ('PP2RPP' = '' OR indicativo = 'PP2RPP') ORDER BY indicativo = 'PP2RPP' DESC, id LIMIT 1);
INSERT IGNORE INTO usuarios (indicativo) VALUES ('PP2RON');
INSERT INTO verificacoes (repetidora_id, indicativo, resultado, comentario, criado_em) SELECT @rid, 'PP2RON', 'no_ar', 'LABRE-DF', '2026-12-13' FROM DUAL WHERE @rid IS NOT NULL AND NOT EXISTS (SELECT 1 FROM verificacoes v WHERE v.repetidora_id = @rid AND v.indicativo = 'PP2RON' AND DATE(v.criado_em) = '2026-12-13');
UPDATE repetidoras SET situacao = 'no_ar', verificada_em = '2026-12-13', verificada_por = 'PP2RON', atualizado_em = NOW(3) WHERE id = @rid AND COALESCE(verificada_em, '1970-01-01') < '2026-12-13';
SET @rid = (SELECT id FROM repetidoras WHERE removida = 0 AND uf = 'GO' AND ABS(tx_estacao - 147.0) < 0.0005 AND ('PP2RPT' = '' OR indicativo = 'PP2RPT') ORDER BY indicativo = 'PP2RPT' DESC, id LIMIT 1);
INSERT IGNORE INTO usuarios (indicativo) VALUES ('PP2REI');
INSERT INTO verificacoes (repetidora_id, indicativo, resultado, comentario, criado_em) SELECT @rid, 'PP2REI', 'no_ar', 'LABRE-DF', '2026-12-05' FROM DUAL WHERE @rid IS NOT NULL AND NOT EXISTS (SELECT 1 FROM verificacoes v WHERE v.repetidora_id = @rid AND v.indicativo = 'PP2REI' AND DATE(v.criado_em) = '2026-12-05');
UPDATE repetidoras SET situacao = 'no_ar', verificada_em = '2026-12-05', verificada_por = 'PP2REI', atualizado_em = NOW(3) WHERE id = @rid AND COALESCE(verificada_em, '1970-01-01') < '2026-12-05';
UPDATE repetidoras r SET
  r.licenca_validade = (SELECT a.validade FROM anatel_radioamador a WHERE a.tipo_estacao = 'Repetidora'
    AND a.indicativo = r.indicativo AND a.uf_estacao = r.uf
    ORDER BY a.frequencias LIKE CONCAT('%', FORMAT(r.tx_estacao, 3, 'de_DE'), ' %') DESC, a.validade IS NULL, a.validade DESC LIMIT 1),
  r.licenciada_em = (SELECT a.primeiro_licenciamento FROM anatel_radioamador a WHERE a.tipo_estacao = 'Repetidora'
    AND a.indicativo = r.indicativo AND a.uf_estacao = r.uf
    ORDER BY a.frequencias LIKE CONCAT('%', FORMAT(r.tx_estacao, 3, 'de_DE'), ' %') DESC, a.validade IS NULL, a.validade DESC LIMIT 1)
WHERE r.removida = 0;
DROP TEMPORARY TABLE IF EXISTS tmp_resp;
CREATE TEMPORARY TABLE tmp_resp AS
SELECT r.id, (SELECT CONCAT(a.fistel, '|', a.nome_entidade) FROM anatel_radioamador a WHERE a.indicativo = r.indicativo
    ORDER BY a.tipo_estacao = 'Repetidora' DESC, a.uf_estacao = r.uf DESC,
      a.frequencias LIKE CONCAT('%', FORMAT(r.tx_estacao, 3, 'de_DE'), ' %') DESC, a.validade IS NULL, a.validade DESC
    LIMIT 1) AS fn
FROM repetidoras r;
UPDATE repetidoras r JOIN tmp_resp x ON x.id = r.id AND x.fn IS NOT NULL SET
  r.responsavel = IF(r.responsavel IS NULL OR r.responsavel = '' OR NOT (r.fistel <=> SUBSTRING_INDEX(x.fn, '|', 1)),
    SUBSTRING(x.fn, LOCATE('|', x.fn) + 1), r.responsavel),
  r.fistel = SUBSTRING_INDEX(x.fn, '|', 1);
DROP TEMPORARY TABLE tmp_resp;
COMMIT;
