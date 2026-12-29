-- Responsável e Fistel de cada repetidora pelo titular na Anatel (pedido do Alex, 18/12/2026): nome completo e Fistel
-- da estação de mesmo indicativo em anatel_radioamador (de preferência a "Repetidora" da mesma UF que lista a
-- frequência de saída). CPF/CNPJ nunca. Vale para todas, inclusive inativas e removidas. O responsável digitado à mão
-- fica, a não ser que o Fistel mude (titular novo). Sem estação na Anatel nada muda. Roda depois de anatel_licencas.sql.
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
