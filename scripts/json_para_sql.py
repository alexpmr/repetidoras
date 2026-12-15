#!/usr/bin/env python3
"""Gera banco/carga_inicial.sql a partir de app/src/main/assets/repetidoras.json.

A carga usa INSERT ... ON DUPLICATE KEY UPDATE pela chave (indicativo, tx, rx, uf, cidade): pode ser rodada de novo
sem duplicar, e só atualiza campos vindos da planilha/CHIRP (não mexe em situação nem verificações).
Linhas de carga anterior que não estão mais no JSON (ex.: duplicatas juntadas) ficam com removida = 1.
Uso: python3 scripts/json_para_sql.py [entrada.json] [saida.sql]
"""
import json
import sys
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
ENTRADA = Path(sys.argv[1]) if len(sys.argv) > 1 else RAIZ / "app" / "src" / "main" / "assets" / "repetidoras.json"
SAIDA = Path(sys.argv[2]) if len(sys.argv) > 2 else RAIZ / "banco" / "carga_inicial.sql"

COLUNAS = ["indicativo", "rx_estacao", "tx_estacao", "satelite", "potencia_w", "altura_m",
           "altitude_m", "lat", "lon", "cidade", "uf", "modo", "tom_tx", "observacao", "situacao", "verificada_por", "verificada_em"]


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


def main():
    reps = json.loads(ENTRADA.read_text(encoding="utf-8"))["repetidoras"]
    linhas = []
    for r in reps:
        valores = [r["indicativo"], r["rx"], r["tx"], r.get("satelite", False), r.get("potencia"),
                   r.get("altura"), r.get("altitude"), r["lat"], r["lon"], r.get("cidade", ""), r.get("uf", ""),
                   r.get("modo"), r.get("tom"), observacao(r),
                   "no_ar" if r.get("verificada_em") else "desconhecida", r.get("verificada_por"), r.get("verificada_em")]
        linhas.append("(" + ",".join(sql(v) for v in valores) + ")")
    # modo e tom: só preenche, nunca apaga o que já está no banco (pode ter vindo de usuários)
    # modo, tom e observação: só preenche, nunca apaga. Situação "no ar" só entra se a verificação
    # importada for mais nova que a do banco (situacao antes de verificada_em: o MySQL avalia em ordem).
    def regra(c):
        if c == "modo":  # o FM padrão não troca um modo já conhecido no banco (pode ter vindo de usuário)
            return "modo=IF(VALUES(modo)='FM' AND modo IS NOT NULL AND modo<>'',modo,COALESCE(VALUES(modo),modo))"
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
    partes = ["-- Gerado por scripts/json_para_sql.py; não editar à mão.", "SET NAMES utf8mb4;", "START TRANSACTION;"]
    # Aferidores da LABRE-DF ("última verificação por"): entram como usuários sem e-mail, para contar no ranking
    aferidores = sorted({r["verificada_por"] for r in reps if r.get("verificada_por")})
    if aferidores:
        partes.append("INSERT IGNORE INTO usuarios (indicativo) VALUES " + ",".join(f"({sql(a)})" for a in aferidores) + ";")
    for i in range(0, len(linhas), 200):
        partes.append(f"INSERT INTO repetidoras ({','.join(COLUNAS)}) VALUES\n" + ",\n".join(linhas[i:i + 200])
                      + f"\nON DUPLICATE KEY UPDATE {atualiza};")
    # Linhas vindas de carga (criado_por NULL) que saíram da base, como duplicatas juntadas pelo
    # planilha_para_json.py, são marcadas como removidas (o app recebe a remoção na sincronização).
    chaves = ",".join(f"({sql(r['indicativo'])},{sql(r['tx'])},{sql(r['rx'])},{sql(r.get('uf', ''))},{sql(r.get('cidade', ''))})" for r in reps)
    fora = (f"r.removida = 0 AND r.criado_por IS NULL AND (r.indicativo, r.tx_estacao, r.rx_estacao, r.uf, r.cidade) NOT IN ({chaves})")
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
    partes.append("INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'carga inicial' "
                  "FROM repetidoras r WHERE NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);")
    partes.append("COMMIT;")
    SAIDA.parent.mkdir(parents=True, exist_ok=True)
    SAIDA.write_text("\n".join(partes) + "\n", encoding="utf-8")
    print(f"{len(linhas)} repetidoras -> {SAIDA}")


if __name__ == "__main__":
    main()
