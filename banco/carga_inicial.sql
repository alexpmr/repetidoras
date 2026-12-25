-- Gerado por scripts/json_para_sql.py; não editar à mão.
SET NAMES utf8mb4;
START TRANSACTION;
INSERT IGNORE INTO repetidoras (indicativo,rx_estacao,tx_estacao,satelite,potencia_w,altura_m,altitude_m,lat,lon,cidade,uf,modo,tom_tx,observacao,situacao,verificada_por,verificada_em,rpt1,rpt2) VALUES
('PP1COL',434.4,439.4,0,NULL,NULL,NULL,-19.5493,-40.6269,'Colatina','ES','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PP1MDD',147.93,147.33,0,NULL,NULL,NULL,-21.0628,-41.3615,'Mimoso do Sul','ES','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PP1RBS',146.05,146.65,0,NULL,NULL,NULL,-19.5493,-40.6269,'Colatina','ES','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PP5PGD',147.6,147.0,0,NULL,NULL,NULL,-28.4339,-49.1949,'Pedras Grandes','SC','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PR2OU',434.5,439.5,0,NULL,NULL,NULL,-22.9797,-49.8697,'Ourinhos','SP','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PR7CPB',147.6,147.0,0,NULL,NULL,NULL,-6.34062,-37.747,'Catolé do Rocha','PB','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PT9TLG',434.925,439.925,0,NULL,NULL,NULL,-20.7849,-51.7007,'Três Lagoas','MS','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PY1BIA',222.5,224.1,0,NULL,NULL,NULL,-22.9129,-43.2003,'Rio de Janeiro','RJ','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PY1JHC',434.925,439.925,0,NULL,NULL,NULL,-23.2221,-44.7175,'Paraty','RJ','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PY1SQM',147.66,147.06,0,NULL,NULL,NULL,-22.9292,-42.5099,'Saquarema','RJ','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PY2FCT',144.61,145.21,0,NULL,NULL,NULL,-22.5832,-47.523,'Iracemápolis','SP','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PY2FHU',434.7,439.7,0,NULL,NULL,NULL,-22.566,-47.397,'Limeira','SP','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PY2FLG',146.09,146.69,0,NULL,NULL,NULL,-23.5329,-46.6395,'São Paulo','SP','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PY2FST',434.05,439.05,0,NULL,NULL,NULL,-22.5832,-47.523,'Iracemápolis','SP','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PY2GAR',144.67,145.27,0,NULL,NULL,NULL,-22.2125,-49.6546,'Garça','SP','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PY2KJO',434.775,439.775,0,NULL,NULL,NULL,-22.566,-47.397,'Limeira','SP','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PY2KMM',434.9,439.9,0,NULL,NULL,NULL,-23.5329,-46.6395,'São Paulo','SP','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PY2KSL',434.525,439.525,0,NULL,NULL,NULL,-22.2171,-49.9501,'Marília','SP','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PY2KVF',144.73,145.33,0,NULL,NULL,NULL,-22.566,-47.397,'Limeira','SP','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PY2KYV',147.66,147.06,0,NULL,NULL,NULL,-22.4146,-49.4084,'Duartina','SP','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PY2LSP',434.4,439.4,0,NULL,NULL,NULL,-23.405639,-46.638583,'Mairiporã','SP','FM',NULL,NULL,'desconhecida',NULL,NULL,NULL,NULL),
('PY3SMU',434.775,439.775,0,NULL,NULL,NULL,-29.6868,-53.8149,'Santa Maria','RS','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PY4EBA',144.67,145.27,0,NULL,NULL,NULL,-19.6239,-43.2312,'Itabira','MG','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PY4IMG',434.85,439.85,0,NULL,NULL,NULL,-19.7276,-50.1966,'Iturama','MG','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PY4PDV',146.13,146.73,0,NULL,NULL,NULL,-22.1576,-45.4562,'Conceição das Pedras','MG','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PY4PDV',434.375,439.375,0,NULL,NULL,NULL,-22.1576,-45.4562,'Conceição das Pedras','MG','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PY5RPG',147.87,147.27,0,NULL,NULL,NULL,-25.0916,-50.1668,'Ponta Grossa','PR','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PY7AAK',146.01,146.61,0,NULL,NULL,NULL,-8.04666,-34.8771,'Recife','PE','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PY7AMH',434.05,439.05,0,NULL,NULL,NULL,-8.61954,-37.1606,'Buíque','PE','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL),
('PY7PNZ',434.325,439.325,0,NULL,NULL,NULL,-9.38866,-40.5027,'Petrolina','PE','FM',NULL,'Posição aproximada','desconhecida',NULL,NULL,NULL,NULL);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PP1COL' AND r.tx_estacao=439.4 AND r.rx_estacao=434.4 AND r.uf='ES' AND r.cidade='Colatina' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PP1MDD' AND r.tx_estacao=147.33 AND r.rx_estacao=147.93 AND r.uf='ES' AND r.cidade='Mimoso do Sul' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PP1RBS' AND r.tx_estacao=146.65 AND r.rx_estacao=146.05 AND r.uf='ES' AND r.cidade='Colatina' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PP5PGD' AND r.tx_estacao=147.0 AND r.rx_estacao=147.6 AND r.uf='SC' AND r.cidade='Pedras Grandes' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PR2OU' AND r.tx_estacao=439.5 AND r.rx_estacao=434.5 AND r.uf='SP' AND r.cidade='Ourinhos' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PR7CPB' AND r.tx_estacao=147.0 AND r.rx_estacao=147.6 AND r.uf='PB' AND r.cidade='Catolé do Rocha' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PT9TLG' AND r.tx_estacao=439.925 AND r.rx_estacao=434.925 AND r.uf='MS' AND r.cidade='Três Lagoas' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PY1BIA' AND r.tx_estacao=224.1 AND r.rx_estacao=222.5 AND r.uf='RJ' AND r.cidade='Rio de Janeiro' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PY1JHC' AND r.tx_estacao=439.925 AND r.rx_estacao=434.925 AND r.uf='RJ' AND r.cidade='Paraty' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PY1SQM' AND r.tx_estacao=147.06 AND r.rx_estacao=147.66 AND r.uf='RJ' AND r.cidade='Saquarema' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PY2FCT' AND r.tx_estacao=145.21 AND r.rx_estacao=144.61 AND r.uf='SP' AND r.cidade='Iracemápolis' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PY2FHU' AND r.tx_estacao=439.7 AND r.rx_estacao=434.7 AND r.uf='SP' AND r.cidade='Limeira' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PY2FLG' AND r.tx_estacao=146.69 AND r.rx_estacao=146.09 AND r.uf='SP' AND r.cidade='São Paulo' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PY2FST' AND r.tx_estacao=439.05 AND r.rx_estacao=434.05 AND r.uf='SP' AND r.cidade='Iracemápolis' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PY2GAR' AND r.tx_estacao=145.27 AND r.rx_estacao=144.67 AND r.uf='SP' AND r.cidade='Garça' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PY2KJO' AND r.tx_estacao=439.775 AND r.rx_estacao=434.775 AND r.uf='SP' AND r.cidade='Limeira' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PY2KMM' AND r.tx_estacao=439.9 AND r.rx_estacao=434.9 AND r.uf='SP' AND r.cidade='São Paulo' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PY2KSL' AND r.tx_estacao=439.525 AND r.rx_estacao=434.525 AND r.uf='SP' AND r.cidade='Marília' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PY2KVF' AND r.tx_estacao=145.33 AND r.rx_estacao=144.73 AND r.uf='SP' AND r.cidade='Limeira' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PY2KYV' AND r.tx_estacao=147.06 AND r.rx_estacao=147.66 AND r.uf='SP' AND r.cidade='Duartina' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PY2LSP' AND r.tx_estacao=439.4 AND r.rx_estacao=434.4 AND r.uf='SP' AND r.cidade='Mairiporã' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PY3SMU' AND r.tx_estacao=439.775 AND r.rx_estacao=434.775 AND r.uf='RS' AND r.cidade='Santa Maria' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PY4EBA' AND r.tx_estacao=145.27 AND r.rx_estacao=144.67 AND r.uf='MG' AND r.cidade='Itabira' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PY4IMG' AND r.tx_estacao=439.85 AND r.rx_estacao=434.85 AND r.uf='MG' AND r.cidade='Iturama' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PY4PDV' AND r.tx_estacao=146.73 AND r.rx_estacao=146.13 AND r.uf='MG' AND r.cidade='Conceição das Pedras' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PY4PDV' AND r.tx_estacao=439.375 AND r.rx_estacao=434.375 AND r.uf='MG' AND r.cidade='Conceição das Pedras' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PY5RPG' AND r.tx_estacao=147.27 AND r.rx_estacao=147.87 AND r.uf='PR' AND r.cidade='Ponta Grossa' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PY7AAK' AND r.tx_estacao=146.61 AND r.rx_estacao=146.01 AND r.uf='PE' AND r.cidade='Recife' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PY7AMH' AND r.tx_estacao=439.05 AND r.rx_estacao=434.05 AND r.uf='PE' AND r.cidade='Buíque' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'importação da Anatel (sincronização)' FROM repetidoras r WHERE r.indicativo='PY7PNZ' AND r.tx_estacao=439.325 AND r.rx_estacao=434.325 AND r.uf='PE' AND r.cidade='Petrolina' AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);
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
