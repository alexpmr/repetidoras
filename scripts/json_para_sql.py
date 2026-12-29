#!/usr/bin/env python3
"""Gera banco/carga_inicial.sql a partir de app/src/main/assets/repetidoras.json.

A carga usa INSERT ... ON DUPLICATE KEY UPDATE pela chave (indicativo, tx, rx, uf, cidade): pode ser rodada de novo
sem duplicar, e só atualiza campos vindos da planilha/CHIRP (não mexe em situação nem verificações).
Linhas de carga anterior que não estão mais no JSON (ex.: duplicatas juntadas) ficam com removida = 1.
Repetidora que mudou de frequência ou de nome de cidade (ex.: correção pela Anatel) mantém a mesma linha no banco:
compara com o JSON do último commit (git HEAD) pelo "id" interno e gera UPDATE da chave antes da carga, com
histórico, para não perder aferições nem histórico. Linhas criadas ou ajustadas por usuários não são renomeadas.
Sem --completa (regra do Alex, 16/12): só entram as repetidoras que não estão no JSON do git HEAD, com INSERT IGNORE;
nada do que já está no banco muda nem é removido. Só a validade da licença da Anatel segue atualizada.
--completa gera a carga inteira (atualiza, renomeia e remove como acima), para remontar o banco.
Uso: python3 scripts/json_para_sql.py [entrada.json] [saida.sql] [--completa]
"""
import json
import subprocess
import sys
from pathlib import Path

ARGS = [a for a in sys.argv[1:] if not a.startswith("--")]

RAIZ = Path(__file__).resolve().parent.parent
ENTRADA = Path(ARGS[0]) if len(ARGS) > 0 else RAIZ / "app" / "src" / "main" / "assets" / "repetidoras.json"
SAIDA = Path(ARGS[1]) if len(ARGS) > 1 else RAIZ / "banco" / "carga_inicial.sql"

COLUNAS = ["indicativo", "rx_estacao", "tx_estacao", "satelite", "potencia_w", "altura_m",
           "altitude_m", "lat", "lon", "cidade", "uf", "modo", "tom_tx", "observacao", "situacao", "verificada_por", "verificada_em",
           "rpt1", "rpt2"]
DSTAR = RAIZ / "data" / "dstar_rpt.csv"


def satelite(r):
    """Regra do Alex (17/12/2026): satélite são todas as PY0, e só elas."""
    return str(r.get("indicativo", "")).upper().startswith("PY0")


def modulos_dstar():
    """(indicativo, escuta) -> letra do módulo D-STAR, do indicativo "PY2KAS C" do dstar.com.br."""
    mods = {}
    if not DSTAR.exists():
        return mods
    for linha in DSTAR.read_text(encoding="utf-8").splitlines():
        if not linha.strip() or linha.startswith("#"):
            continue
        c = linha.split(";")
        if len(c) < 7 or c[6] != "D":
            continue
        partes = c[3].split()
        if len(partes) == 2 and len(partes[1]) == 1 and partes[1].isalpha():
            try:
                mods[(partes[0], round(float(c[4]), 4))] = partes[1].upper()
            except ValueError:
                pass
    return mods


def rpt(r, mods):
    """RPT1/RPT2 de uma repetidora D-STAR (itens 35 e 38): módulo do dstar.com.br ou, sem ele, pela banda
    (A = 23 cm, B = 70 cm, C = 2 m); RPT2 = gateway G. Indicativo completado com espaços até o 7º caractere."""
    if "D-STAR" not in (r.get("modo") or "") or len(r["indicativo"]) > 7:
        return None, None
    tx = float(r["tx"])
    mod = mods.get((r["indicativo"], round(tx, 4))) or ("C" if 144 <= tx <= 148 else "B" if 420 <= tx <= 450
                                                       else "A" if 1240 <= tx <= 1300 else None)
    if not mod:
        return None, None
    base = r["indicativo"].ljust(7)
    return base + mod, base + "G"


def sql(v):
    if v is None:
        return "NULL"
    if isinstance(v, bool):
        return "1" if v else "0"
    if isinstance(v, (int, float)):
        return repr(v)
    return "'" + str(v).replace("\\", "\\\\").replace("'", "''") + "'"


def observacao(r):
    partes = [r.get("obs")]
    if r.get("verificada_em"):
        partes.append(f"Verificada no ar em {r['verificada_em']}" + (f" por {r['verificada_por']}" if r.get("verificada_por") else "")
                      + " (LABRE-DF)")
    if "posição" in (r.get("fonte") or ""):
        partes.append("Posição aproximada")
    return "; ".join(p for p in partes if p) or None


def anteriores():
    """Repetidoras do JSON do último commit (vazio se não houver git)."""
    try:
        rel = ENTRADA.resolve().relative_to(RAIZ)
        txt = subprocess.run(["git", "-C", str(RAIZ), "show", f"HEAD:{rel.as_posix()}"], capture_output=True,
                             check=True, text=True).stdout
        return json.loads(txt)["repetidoras"]
    except (subprocess.CalledProcessError, ValueError, OSError):
        return []


def pares_antes_depois(antes, reps):
    """Casa cada repetidora com a sua versão anterior. O "id" interno se repete (mesma estação com várias
    frequências), então o grupo é id + posição; dentro do grupo, primeiro as que não mudaram de frequência e,
    se sobrar exatamente uma de cada lado, essas duas."""
    grupo = lambda r: (r["id"], r["lat"], r["lon"], r["indicativo"], r.get("uf"))
    velhos = {}
    for a in antes:
        velhos.setdefault(grupo(a), []).append(a)
    novos = {}
    for r in reps:
        novos.setdefault(grupo(r), []).append(r)
    for g, rs in novos.items():
        vs = list(velhos.get(g, []))
        sobra = []
        for r in rs:
            a = next((a for a in vs if (a["tx"], a["rx"]) == (r["tx"], r["rx"])), None)
            if a:
                vs.remove(a)
                yield a, r
            else:
                sobra.append(r)
        if len(sobra) == 1 and len(vs) == 1:
            yield vs[0], sobra[0]


def renomeacoes(reps):
    partes = []
    for a, r in pares_antes_depois(anteriores(), reps):
        mudou = [(c, a.get(c), r.get(c)) for c in ("tx", "rx", "cidade") if a.get(c) != r.get(c)]
        if not mudou:
            continue
        chave = (f"r.indicativo={sql(r['indicativo'])} AND r.uf={sql(r.get('uf', ''))} AND r.tx_estacao={sql(a['tx'])}"
                 f" AND r.rx_estacao={sql(a['rx'])} AND r.cidade={sql(a.get('cidade', ''))} AND r.removida = 0"
                 " AND r.criado_por IS NULL AND NOT EXISTS (SELECT 1 FROM historico u WHERE u.repetidora_id = r.id"
                 " AND u.indicativo IS NOT NULL AND u.acao = 'ajuste' AND u.situacao = 'aplicada')")
        # Só renomeia se a chave nova estiver livre (senão a carga reativa a linha que já tem essa chave)
        livre = (f"NOT EXISTS (SELECT 1 FROM (SELECT indicativo, tx_estacao, rx_estacao, uf, cidade FROM repetidoras) x "
                 f"WHERE x.indicativo={sql(r['indicativo'])} AND x.tx_estacao={sql(r['tx'])} AND x.rx_estacao={sql(r['rx'])}"
                 f" AND x.uf={sql(r.get('uf', ''))} AND x.cidade={sql(r.get('cidade', ''))})")
        for c, velho, novo in mudou:
            campo = {"tx": "tx_estacao", "rx": "rx_estacao"}.get(c, c)
            partes.append("INSERT INTO historico (repetidora_id, acao, campo, valor_antigo, valor_novo, comentario) "
                          f"SELECT r.id, 'ajuste', '{campo}', {sql(str(velho))}, {sql(str(novo))}, "
                          f"'correção pela Anatel (dados abertos)' FROM repetidoras r WHERE {chave} AND {livre};")
        partes.append(f"UPDATE IGNORE repetidoras r SET r.tx_estacao={sql(r['tx'])}, r.rx_estacao={sql(r['rx'])}, "
                      f"r.cidade={sql(r.get('cidade', ''))} WHERE {chave} AND {livre};")
    return partes


def decisoes_incluir():
    """Inclusões decididas pelo Alex na triagem (data/decisoes_anatel.csv, ação incluir = "Manter as duas")."""
    arq = RAIZ / "data" / "decisoes_anatel.csv"
    out = set()
    if arq.exists():
        for l in arq.read_text(encoding="utf-8").splitlines():
            c = l.split(";")
            if len(c) >= 8 and c[0] == "incluir":
                out.add((c[1], round(float(c[5]), 5), c[7]))
    return out


def origem(r, triagem):
    """Comentário da inclusão no histórico: diz se veio da triagem do Alex ou da sincronização com uma fonte."""
    if (r["indicativo"], round(r["tx"], 5), r.get("cidade", "")) in triagem:
        return "triagem do Alex (PT2VHF): manter as duas"
    rid, fonte = r.get("id", ""), r.get("fonte") or ""
    if rid.endswith("-DSTAR") or r.get("_dstar"):
        return "importação do dstar.com.br (sincronização)"
    if rid.endswith("-LABREDF") or r.get("_labre"):
        return "importação da LABRE-DF (sincronização)"
    if rid.endswith("-ANATEL") or fonte.startswith("Anatel"):
        return "importação da Anatel (sincronização)"
    if fonte.startswith("informada por"):
        return fonte
    return "carga inicial"


def afericoes_labre():
    """Aferições da LABRE-DF ("última verificação por") entram sempre, também nas repetidoras que já estão na base:
    é uma aferição nova (linha em verificacoes), não uma mudança nos dados, então não vai para a triagem."""
    arq = RAIZ / "data" / "labredf.csv"
    out = []
    if not arq.exists():
        return out
    for l in arq.read_text(encoding="utf-8").splitlines():
        if l.startswith("#") or not l.strip():
            continue
        c = l.split(";")
        if len(c) < 10 or not c[8] or not c[9]:
            continue
        ind, uf, tx, em, por = c[0].strip(), c[1].strip(), float(c[3]), c[8].strip(), c[9].strip()
        out.append(f"SET @rid = (SELECT id FROM repetidoras WHERE removida = 0 AND uf = {sql(uf)} AND ABS(tx_estacao - {tx}) < 0.0005 "
                   f"AND ({sql(ind)} = '' OR indicativo = {sql(ind)}) ORDER BY indicativo = {sql(ind)} DESC, id LIMIT 1);")
        out.append(f"INSERT IGNORE INTO usuarios (indicativo) VALUES ({sql(por)});")
        out.append("INSERT INTO verificacoes (repetidora_id, indicativo, resultado, comentario, criado_em) "
                   f"SELECT @rid, {sql(por)}, 'no_ar', 'LABRE-DF', {sql(em)} FROM DUAL WHERE @rid IS NOT NULL AND NOT EXISTS "
                   f"(SELECT 1 FROM verificacoes v WHERE v.repetidora_id = @rid AND v.indicativo = {sql(por)} AND DATE(v.criado_em) = {sql(em)});")
        out.append(f"UPDATE repetidoras SET situacao = 'no_ar', verificada_em = {sql(em)}, verificada_por = {sql(por)}, atualizado_em = NOW(3) "
                   f"WHERE id = @rid AND COALESCE(verificada_em, '1970-01-01') < {sql(em)};")
    return out


def chave_rep(r):
    return (r["indicativo"], round(r["tx"], 5), round(r["rx"], 5), r.get("uf", ""), r.get("cidade", ""))


def main():
    reps = json.loads(ENTRADA.read_text(encoding="utf-8"))["repetidoras"]
    completa = "--completa" in sys.argv
    if not completa:
        ja = {chave_rep(r) for r in anteriores()}
        reps = [r for r in reps if chave_rep(r) not in ja]
    linhas = []
    mods = modulos_dstar()
    for r in reps:
        valores = [r["indicativo"], r["rx"], r["tx"], satelite(r), r.get("potencia"),
                   r.get("altura"), r.get("altitude"), r["lat"], r["lon"], r.get("cidade", ""), r.get("uf", ""),
                   r.get("modo"), r.get("tom"), observacao(r),
                   "no_ar" if r.get("verificada_em") else "desconhecida", r.get("verificada_por"), r.get("verificada_em"),
                   *rpt(r, mods)]
        linhas.append("(" + ",".join(sql(v) for v in valores) + ")")
    # modo e tom: só preenche, nunca apaga o que já está no banco (pode ter vindo de usuários)
    # modo, tom e observação: só preenche, nunca apaga. Situação "no ar" só entra se a verificação
    # importada for mais nova que a do banco (situacao antes de verificada_em: o MySQL avalia em ordem).
    def regra(c):
        if c == "modo":  # o FM padrão não troca um modo já conhecido no banco (pode ter vindo de usuário)
            return "modo=IF(VALUES(modo)='FM' AND modo IS NOT NULL AND modo<>'',modo,COALESCE(VALUES(modo),modo))"
        if c in ("rpt1", "rpt2"):  # só preenche o que está vazio (pode ter vindo de usuário)
            return f"{c}=COALESCE({c},VALUES({c}))"
        if c == "tom_tx":
            return f"{c}=COALESCE(VALUES({c}),{c})"
        if c == "observacao":  # a nota de posição aproximada sai quando a posição passa a ser a da Anatel
            return "observacao=COALESCE(VALUES(observacao),NULLIF(observacao,'Posição aproximada'))"
        if c == "situacao":
            return "situacao=IF(VALUES(verificada_em) > COALESCE(verificada_em,'1970-01-01'),VALUES(situacao),situacao)"
        if c == "verificada_por":  # quem aferiu acompanha a verificação mais nova
            return ("verificada_por=IF(VALUES(verificada_em) >= COALESCE(verificada_em,'1970-01-01'),"
                    "COALESCE(VALUES(verificada_por),verificada_por),verificada_por)")
        if c == "verificada_em":
            return "verificada_em=GREATEST(COALESCE(VALUES(verificada_em),verificada_em),COALESCE(verificada_em,VALUES(verificada_em)))"
        return f"{c}=VALUES({c})"
    atualiza = ",".join(regra(c) for c in COLUNAS if c not in ("indicativo", "rx_estacao", "tx_estacao"))
    # Linha de carga removida antes (ex.: duplicata juntada) que voltou ao JSON volta a valer, menos se um usuário a removeu
    atualiza += (",removida=IF(removida=1 AND criado_por IS NULL AND NOT EXISTS (SELECT 1 FROM historico u WHERE "
                 "u.repetidora_id=id AND u.indicativo IS NOT NULL AND u.acao='remocao'),0,removida)")
    partes = ["-- Gerado por scripts/json_para_sql.py; não editar à mão.", "SET NAMES utf8mb4;", "START TRANSACTION;"]
    if completa:
        partes += renomeacoes(reps)
    # Aferidores da LABRE-DF ("última verificação por"): entram como usuários sem e-mail, para contar no ranking
    aferidores = sorted({r["verificada_por"] for r in reps if r.get("verificada_por")})
    if aferidores:
        partes.append("INSERT IGNORE INTO usuarios (indicativo) VALUES " + ",".join(f"({sql(a)})" for a in aferidores) + ";")
    for i in range(0, len(linhas), 200):
        if completa:
            partes.append(f"INSERT INTO repetidoras ({','.join(COLUNAS)}) VALUES\n" + ",\n".join(linhas[i:i + 200])
                          + f"\nON DUPLICATE KEY UPDATE {atualiza};")
        else:
            partes.append(f"INSERT IGNORE INTO repetidoras ({','.join(COLUNAS)}) VALUES\n" + ",\n".join(linhas[i:i + 200]) + ";")
    # Linhas vindas de carga (criado_por NULL) que saíram da base, como duplicatas juntadas pelo
    # planilha_para_json.py, são marcadas como removidas (o app recebe a remoção na sincronização).
    chaves = completa and ",".join(f"({sql(r['indicativo'])},{sql(r['tx'])},{sql(r['rx'])},{sql(r.get('uf', ''))},{sql(r.get('cidade', ''))})" for r in reps)
    fora = (f"r.removida = 0 AND r.criado_por IS NULL AND (r.indicativo, r.tx_estacao, r.rx_estacao, r.uf, r.cidade) NOT IN ({chaves})")
    if completa:
        partes.append("INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'remocao', "
                      f"'fora da base importada (duplicata ou removida da fonte)' FROM repetidoras r WHERE {fora};")
        partes.append(f"UPDATE repetidoras r SET r.removida = 1 WHERE {fora};")
    # Cada verificação da LABRE-DF vira uma linha em verificacoes (uma só por repetidora, aferidor e data)
    for r in reps:
        if r.get("verificada_por") and r.get("verificada_em"):
            chave = (f"r.indicativo={sql(r['indicativo'])} AND r.tx_estacao={sql(r['tx'])} AND r.rx_estacao={sql(r['rx'])}"
                     f" AND r.uf={sql(r.get('uf', ''))} AND r.cidade={sql(r.get('cidade', ''))}")
            partes.append(
                "INSERT INTO verificacoes (repetidora_id, indicativo, resultado, tom_usado, comentario, criado_em) "
                f"SELECT r.id, {sql(r['verificada_por'])}, 'no_ar', {sql(r.get('tom'))}, 'LABRE-DF', {sql(r['verificada_em'])} "
                f"FROM repetidoras r WHERE {chave} AND NOT EXISTS (SELECT 1 FROM verificacoes v WHERE v.repetidora_id = r.id "
                f"AND v.indicativo = {sql(r['verificada_por'])} AND DATE(v.criado_em) = {sql(r['verificada_em'])});")
    triagem = decisoes_incluir()
    for r in reps if not completa else []:  # novas: o histórico diz de onde vieram
        partes.append(
            f"INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', {sql(origem(r, triagem))} "
            f"FROM repetidoras r WHERE r.indicativo={sql(r['indicativo'])} AND r.tx_estacao={sql(r['tx'])} "
            f"AND r.rx_estacao={sql(r['rx'])} AND r.uf={sql(r.get('uf', ''))} AND r.cidade={sql(r.get('cidade', ''))} "
            "AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);")
    partes.append("INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'carga inicial' "
                  "FROM repetidoras r WHERE NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);")
    if not completa:
        partes += afericoes_labre()
    # validade e data da licença da Anatel (itens 18 e 19); responsável e Fistel do titular (Alex, 18/12/2026)
    for nome in ("anatel_licencas.sql", "anatel_responsavel.sql"):
        arq = RAIZ / "banco" / nome
        if arq.exists():
            partes.append("\n".join(l for l in arq.read_text(encoding="utf-8").splitlines() if not l.startswith("--")))
    partes.append("COMMIT;")
    SAIDA.parent.mkdir(parents=True, exist_ok=True)
    SAIDA.write_text("\n".join(partes) + "\n", encoding="utf-8")
    print(f"{len(linhas)} repetidoras {'(carga completa)' if completa else 'novas'} -> {SAIDA}")


if __name__ == "__main__":
    main()
