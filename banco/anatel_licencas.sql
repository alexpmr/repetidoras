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
