// Carga da tabela anatel_radioamador pelo navegador (Claude in Chrome), sem passar dados pessoais pelo repositório.
// 1) Abrir uma aba em https://www.anatel.gov.br/ e rodar este código (javascript_tool): baixa o zip dos dados abertos,
//    extrai Estacoes_Radioamador.csv e monta window.__passos (lotes de INSERT e os passos finais).
// 2) O código põe um botão "ABRIR PMA"; um clique real nele abre o phpMyAdmin (já logado pelo hPanel).
// 3) Na aba do phpMyAdmin, rodar o executor do fim deste arquivo; nesta aba, mandar os passos (ver lá).
(async () => {
  const URL = '/dadosabertos/paineis_de_dados/outorga_e_licenciamento/estacoes_licenciadas.zip';
  const buf = new Uint8Array(await (await fetch(URL, { cache: 'no-store' })).arrayBuffer());
  const dv = new DataView(buf.buffer);
  let eocd = buf.length - 22;
  while (eocd > 0 && dv.getUint32(eocd, true) !== 0x06054b50) eocd--;
  let cd = dv.getUint32(eocd + 16, true), n = dv.getUint16(eocd + 10, true);
  if (cd === 0xffffffff || n === 0xffff) {            // zip64
    const loc = eocd - 20, z64 = Number(dv.getBigUint64(loc + 8, true));
    n = Number(dv.getBigUint64(z64 + 32, true)); cd = Number(dv.getBigUint64(z64 + 48, true));
  }
  let p = cd, alvo = null;
  for (let i = 0; i < n; i++) {
    const metodo = dv.getUint16(p + 10, true), csize = dv.getUint32(p + 20, true);
    const ln = dv.getUint16(p + 28, true), le = dv.getUint16(p + 30, true), lc = dv.getUint16(p + 32, true);
    let off = dv.getUint32(p + 42, true);
    const nome = new TextDecoder().decode(buf.subarray(p + 46, p + 46 + ln));
    if (nome.endsWith('Estacoes_Radioamador.csv')) {
      let csz = csize;
      if (off === 0xffffffff || csz === 0xffffffff) {   // campos zip64 no extra
        let e = p + 46 + ln; const fim = e + le;
        while (e < fim) {
          const id = dv.getUint16(e, true), sz = dv.getUint16(e + 2, true);
          if (id === 1) { let q = e + 4;
            if (dv.getUint32(p + 24, true) === 0xffffffff) q += 8;
            if (csz === 0xffffffff) { csz = Number(dv.getBigUint64(q, true)); q += 8; }
            if (off === 0xffffffff) off = Number(dv.getBigUint64(q, true)); }
          e += 4 + sz;
        }
      }
      alvo = { metodo, csz, off };
    }
    p += 46 + ln + le + lc;
  }
  const dados = alvo.off + 30 + dv.getUint16(alvo.off + 26, true) + dv.getUint16(alvo.off + 28, true);
  let bytes = buf.subarray(dados, dados + alvo.csz);
  if (alvo.metodo === 8) bytes = new Uint8Array(await new Response(
    new Blob([bytes]).stream().pipeThrough(new DecompressionStream('deflate-raw'))).arrayBuffer());
  const linhas = new TextDecoder('utf-8').decode(bytes).replace(/^﻿/, '').split(/\r?\n/).filter(l => l.trim());
  linhas.shift();                                     // cabeçalho
  const hoje = new Date().toISOString().slice(0, 10);
  // mesmo texto de banco/radioamadores_eventos.sql
  const EVENTOS_DDL = 'CREATE TABLE IF NOT EXISTS radioamadores_eventos (id INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY, ' +
    "tipo ENUM('novo','baixa') NOT NULL, indicativo VARCHAR(12) NOT NULL, classe CHAR(1) NULL, nome VARCHAR(200) NULL, " +
    'cidade VARCHAR(80) NULL, uf VARCHAR(5) NULL, carga DATE NOT NULL, criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, ' +
    'UNIQUE KEY uq_evento (tipo, indicativo, carga), KEY ix_evento_carga (carga)) ' +
    'ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;';
  const s = v => { v = (v ?? '').trim(); return v === '' || v === 'N/I' ? 'NULL' : "'" + v.replace(/\\/g, '\\\\').replace(/'/g, "''") + "'"; };
  const d = v => { const m = /^(\d{2})\/(\d{2})\/(\d{4})$/.exec((v ?? '').trim()); return m ? `'${m[3]}-${m[2]}-${m[1]}'` : 'NULL'; };
  // CSV com ';' e campos entre aspas (repetidoras com várias frequências vêm "f1;f2").
  const campos = l => {
    const out = []; let cur = '', q = false;
    for (let i = 0; i < l.length; i++) {
      const ch = l[i];
      if (q) { if (ch === '"') { if (l[i + 1] === '"') { cur += '"'; i++; } else q = false; } else cur += ch; }
      else if (ch === '"') q = true;
      else if (ch === ';') { out.push(cur); cur = ''; }
      else cur += ch;
    }
    out.push(cur); return out;
  };
  const vals = [];
  for (const l of linhas) {
    const c = campos(l);
    const ind = (c[5] || '').trim().toUpperCase();
    if (!ind || ind === 'N/I') continue;
    vals.push(`(${[s(c[0]), s(c[1]), s(c[2]), s(c[3]), s(c[4]), s(ind), s(c[6]), s(c[7]), s(c[8]), s(c[9]), s(c[10]),
      s(c[11]), s(c[12]), s(c[13]), d(c[14]), d(c[15]), d(c[16]), s(c[17]), `'${hoje}'`].join(',')})`);
  }
  const cols = 'tipo_identificacao,cpf_cnpj_mascarado,nome_entidade,fistel,servico,indicativo,numero_estacao,uf_entidade,' +
    'coer,nome_estacao,tipo_estacao,frequencias,municipio_estacao,uf_estacao,primeiro_licenciamento,' +
    'ultimo_licenciamento,validade,status_validade,atualizado_em';
  // Desde 18/12/2026 o import único do phpMyAdmin (15 MB numa transação) responde 500: a carga vai em passos pelo
  // route=/sql. Os lotes entram em anatel_novo; no fim a tabela é trocada por RENAME (a antiga fica até a troca).
  // Radioamadores novos e baixas (banco/radioamadores_eventos.sql): retrato por indicativo pessoal antes e depois da
  // carga, em tabelas comuns com índice (sem índice o NOT EXISTS trava). Só grava se havia carga anterior e se a nova
  // não encolheu mais de 10% (arquivo truncado viraria baixa em massa).
  const retrato = (t, origem) => `CREATE TABLE ${t} (KEY (indicativo)) AS SELECT indicativo, ` +
    "MIN(CASE WHEN UPPER(RIGHT(TRIM(coer), 1)) IN ('A','B','C') THEN UPPER(RIGHT(TRIM(coer), 1)) END) AS classe, " +
    'MAX(nome_entidade) AS nome, ' +
    "SUBSTRING_INDEX(GROUP_CONCAT(municipio_estacao ORDER BY tipo_estacao = 'Fixa' DESC SEPARATOR '|'), '|', 1) AS cidade, " +
    "MAX(COALESCE(NULLIF(TRIM(uf_entidade), ''), NULLIF(TRIM(uf_estacao), ''))) AS uf " +
    `FROM ${origem} WHERE COALESCE(tipo_estacao, '') NOT LIKE '%epetidor%' ` +
    "AND indicativo REGEXP '^(P[P-Y]|Z[V-Z])[0-9][A-Z]{1,3}$' GROUP BY indicativo";
  const okCarga = '(SELECT COUNT(*) FROM ra_antes) > 0 AND (SELECT COUNT(*) FROM ra_depois) >= 0.9 * (SELECT COUNT(*) FROM ra_antes)';
  const lotes = [];
  for (let i = 0; i < vals.length; i += 1000)
    lotes.push(`INSERT INTO anatel_novo (${cols}) VALUES\n${vals.slice(i, i + 1000).join(',\n')}`);
  const passos = [EVENTOS_DDL.replace(/;$/, ''), 'DROP TABLE IF EXISTS anatel_novo, ra_antes, ra_depois, tmp_resp',
    'CREATE TABLE anatel_novo LIKE anatel_radioamador', ...lotes,
    // conferência antes de trocar: a carga nova tem de ter ao menos 90% da atual
    '/*conferir*/ SELECT (SELECT COUNT(*) FROM anatel_novo) >= 0.9 * (SELECT COUNT(*) FROM anatel_radioamador) AS ok',
    retrato('ra_antes', 'anatel_radioamador'), retrato('ra_depois', 'anatel_novo'),
    'INSERT IGNORE INTO radioamadores_eventos (tipo, indicativo, classe, nome, cidade, uf, carga) ' +
    `SELECT 'novo', d.indicativo, d.classe, d.nome, d.cidade, d.uf, '${hoje}' FROM ra_depois d ` +
    `WHERE ${okCarga} AND NOT EXISTS (SELECT 1 FROM ra_antes a WHERE a.indicativo = d.indicativo)`,
    'INSERT IGNORE INTO radioamadores_eventos (tipo, indicativo, classe, nome, cidade, uf, carga) ' +
    `SELECT 'baixa', a.indicativo, a.classe, a.nome, a.cidade, a.uf, '${hoje}' FROM ra_antes a ` +
    `WHERE ${okCarga} AND NOT EXISTS (SELECT 1 FROM ra_depois d WHERE d.indicativo = a.indicativo)`,
    'RENAME TABLE anatel_radioamador TO anatel_velho, anatel_novo TO anatel_radioamador',
    'DROP TABLE anatel_velho, ra_antes, ra_depois',
    'DELETE FROM indicativos_anatel',
    "INSERT INTO indicativos_anatel (indicativo, atualizado_em) SELECT DISTINCT indicativo, atualizado_em FROM anatel_radioamador " +
    "WHERE indicativo REGEXP '^(P[P-Y]|Z[V-Z])[0-9][A-Z]{1,3}$'",
    // validade e data da licença de cada repetidora: mesmo texto de banco/anatel_licencas.sql (itens 18 e 19)
    'UPDATE repetidoras r SET ' +
    '  r.licenca_validade = (SELECT a.validade FROM anatel_radioamador a WHERE a.tipo_estacao = \'Repetidora\' ' +
    '    AND a.indicativo = r.indicativo AND a.uf_estacao = r.uf ' +
    '    ORDER BY a.frequencias LIKE CONCAT(\'%\', FORMAT(r.tx_estacao, 3, \'de_DE\'), \' %\') DESC, a.validade IS NULL, a.validade DESC LIMIT 1), ' +
    '  r.licenciada_em = (SELECT a.primeiro_licenciamento FROM anatel_radioamador a WHERE a.tipo_estacao = \'Repetidora\' ' +
    '    AND a.indicativo = r.indicativo AND a.uf_estacao = r.uf ' +
    '    ORDER BY a.frequencias LIKE CONCAT(\'%\', FORMAT(r.tx_estacao, 3, \'de_DE\'), \' %\') DESC, a.validade IS NULL, a.validade DESC LIMIT 1) ' +
    'WHERE r.removida = 0',
    // responsável (nome do titular) e Fistel: mesma regra de banco/anatel_responsavel.sql (Alex, 18/12/2026)
    'CREATE TABLE tmp_resp (PRIMARY KEY (id)) AS SELECT r.id, (SELECT CONCAT(a.fistel, \'|\', a.nome_entidade) FROM anatel_radioamador a ' +
    '  WHERE a.indicativo = r.indicativo ORDER BY a.tipo_estacao = \'Repetidora\' DESC, a.uf_estacao = r.uf DESC, ' +
    '  a.frequencias LIKE CONCAT(\'%\', FORMAT(r.tx_estacao, 3, \'de_DE\'), \' %\') DESC, a.validade IS NULL, a.validade DESC LIMIT 1) AS fn ' +
    'FROM repetidoras r',
    'UPDATE repetidoras r JOIN tmp_resp x ON x.id = r.id AND x.fn IS NOT NULL SET ' +
    '  r.responsavel = IF(r.responsavel IS NULL OR r.responsavel = \'\' OR NOT (r.fistel <=> SUBSTRING_INDEX(x.fn, \'|\', 1)), ' +
    '    SUBSTRING(x.fn, LOCATE(\'|\', x.fn) + 1), r.responsavel), ' +
    '  r.fistel = SUBSTRING_INDEX(x.fn, \'|\', 1)',
    'DROP TABLE tmp_resp'];
  window.__passos = passos;
  if (!document.getElementById('__abrir')) {
    const b = document.createElement('button'); b.id = '__abrir'; b.textContent = 'ABRIR PMA';
    b.style.cssText = 'position:fixed;top:10px;left:300px;z-index:99999;padding:20px;background:red;color:#fff';
    b.onclick = () => { window.__w = window.open('https://auth-db1844.hstgr.io/index.php?db=u425340634_repetidoras', '_blank'); };
    document.body.appendChild(b);
  }
  window.__resumo = { estacoes: vals.length, passos: passos.length };
})();

// Na aba do phpMyAdmin (aberta pelo botão), antes de enviar: o executor abaixo recebe os passos e roda um por vez,
// com 300 ms entre eles, parando no primeiro erro (window.__exec mostra o andamento). Depois, nesta aba:
// window.__w.postMessage(window.__passos, 'https://auth-db1844.hstgr.io')
//
// window.__exec = {i: 0, erro: null};
// window.addEventListener('message', async e => {
//   if (e.origin !== 'https://www.anatel.gov.br' || !Array.isArray(e.data)) return;
//   const tok = CommonParams.get('token');
//   for (const [i, q] of e.data.entries()) {
//     window.__exec.i = i; await new Promise(x => setTimeout(x, 300));
//     const fd = new URLSearchParams({ db: 'u425340634_repetidoras', sql_query: q, token: tok, ajax_request: 'true' });
//     const j = await (await fetch('index.php?route=/sql', { method: 'POST', body: fd })).json().catch(() => ({}));
//     if (!j.success) { window.__exec.erro = i + ': ' + String(j.error || 'sem resposta').replace(/<[^>]+>/g, ' ').slice(0, 300); return; }
//     if (q.startsWith('/*conferir*/')) {  // a carga nova encolheu mais de 10%: para antes de trocar a tabela
//       const d = document.createElement('div'); d.innerHTML = j.message;
//       if ((d.querySelector('table.table_results td.data') || {}).innerText !== '1') { window.__exec.erro = i + ': carga encolheu'; return; }
//     }
//   }
//   window.__exec.fim = true;
// });
