#!/usr/bin/env python3
"""Gera banco/carga_inicial.sql a partir de app/src/main/assets/repetidoras.json.

A carga usa INSERT ... ON DUPLICATE KEY UPDATE pela chave (codigo, tx, rx): pode ser rodada de novo
sem duplicar, e só atualiza campos vindos da planilha/CHIRP (não mexe em situação nem verificações).
Uso: python3 scripts/json_para_sql.py [entrada.json] [saida.sql]
"""
import json
import sys
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
ENTRADA = Path(sys.argv[1]) if len(sys.argv) > 1 else RAIZ / "app" / "src" / "main" / "assets" / "repetidoras.json"
SAIDA = Path(sys.argv[2]) if len(sys.argv) > 2 else RAIZ / "banco" / "carga_inicial.sql"

COLUNAS = ["codigo", "indicativo", "rx_estacao", "tx_estacao", "satelite", "potencia_w", "altura_m",
           "altitude_m", "lat", "lon", "cidade", "uf", "modo", "tom_tx", "origem", "fonte"]


def sql(v):
    if v is None:
        return "NULL"
    if isinstance(v, bool):
        return "1" if v else "0"
    if isinstance(v, (int, float)):
        return repr(v)
    return "'" + str(v).replace("\\", "\\\\").replace("'", "''") + "'"


def main():
    reps = json.loads(ENTRADA.read_text(encoding="utf-8"))["repetidoras"]
    linhas = []
    for r in reps:
        fonte = r.get("fonte")
        valores = [r["id"], r["indicativo"], r["rx"], r["tx"], r.get("satelite", False), r.get("potencia"),
                   r.get("altura"), r.get("altitude"), r["lat"], r["lon"], r.get("cidade", ""), r.get("uf", ""),
                   r.get("modo"), r.get("tom"), "chirp" if fonte and "CHIRP" in fonte and r.get("potencia") is None else "anatel",
                   fonte or "Anatel (repetidoras.xlsx)"]
        linhas.append("(" + ",".join(sql(v) for v in valores) + ")")
    atualiza = ",".join(f"{c}=VALUES({c})" for c in COLUNAS if c not in ("codigo", "rx_estacao", "tx_estacao", "origem"))
    partes = ["-- Gerado por scripts/json_para_sql.py; não editar à mão.", "SET NAMES utf8mb4;", "START TRANSACTION;"]
    for i in range(0, len(linhas), 200):
        partes.append(f"INSERT INTO repetidoras ({','.join(COLUNAS)}) VALUES\n" + ",\n".join(linhas[i:i + 200])
                      + f"\nON DUPLICATE KEY UPDATE {atualiza};")
    partes.append("INSERT INTO historico (repetidora_id, acao, comentario) SELECT r.id, 'inclusao', 'carga inicial' "
                  "FROM repetidoras r WHERE NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id = r.id);")
    partes.append("COMMIT;")
    SAIDA.parent.mkdir(parents=True, exist_ok=True)
    SAIDA.write_text("\n".join(partes) + "\n", encoding="utf-8")
    print(f"{len(linhas)} repetidoras -> {SAIDA}")


if __name__ == "__main__":
    main()
