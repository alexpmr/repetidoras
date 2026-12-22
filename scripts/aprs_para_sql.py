#!/usr/bin/env python3
"""Gera o SQL que inclui digipeaters e iGates APRS no banco do site, a partir de data/aprs_kml_*.csv.

Só acrescenta: estação cujo indicativo (com SSID) já está no banco como APRS, mesmo removida, fica como está.
Pode ser executado mais de uma vez. Para desfazer, o comentário da carga fica em `historico`.
Uso: python3 scripts/aprs_para_sql.py entrada.csv saida.sql [digi|igate]   (sem o último, entram os dois)
"""
import csv
import sys

PAPEL = {"digi": "Digipeater APRS", "igate": "iGate APRS"}
COMENTARIO = "importação do KML do PT2VHF APRS Client (22/12/2026)"


def sql(v):
    return "'" + str(v).replace("\\", "\\\\").replace("'", "''") + "'"


def gerar(linhas):
    """Dois comandos (estações e histórico); no phpMyAdmin, a rota /sql aceita um por vez."""
    campos = ["i", "rx", "tx", "la", "lo", "c", "u", "m", "o"]
    selects = []
    for r in linhas:
        f = f"{float(r['freq_mhz']):.5f}"
        v = [sql(r["indicativo"]), f, f, f"{float(r['lat']):.6f}", f"{float(r['lon']):.6f}", sql(r["cidade"]),
             sql(r["uf"]), "'APRS'", sql(PAPEL[r["papel"]])]
        selects.append("SELECT " + ",".join(v if selects else [f"{x} AS {n}" for x, n in zip(v, campos)]))
    estacoes = (
        "INSERT INTO repetidoras (indicativo,rx_estacao,tx_estacao,lat,lon,cidade,uf,modo,observacao) SELECT v.* FROM (\n"
        + "\nUNION ALL ".join(selects)
        + "\n) v WHERE NOT EXISTS (SELECT 1 FROM repetidoras x WHERE x.modo='APRS' AND x.indicativo=v.i);")
    # histórico só das que entraram agora (as antigas já têm o delas)
    nomes = ",".join(sql(r["indicativo"]) for r in linhas)
    historico = (
        "INSERT INTO historico (repetidora_id,acao,comentario) "
        f"SELECT r.id,'inclusao',{sql(COMENTARIO)} FROM repetidoras r WHERE r.modo='APRS' AND r.criado_por IS NULL "
        f"AND r.indicativo IN ({nomes}) AND NOT EXISTS (SELECT 1 FROM historico h WHERE h.repetidora_id=r.id);")
    return estacoes + "\n" + historico + "\n"


if __name__ == "__main__":
    papel = sys.argv[3] if len(sys.argv) > 3 else None
    with open(sys.argv[1], encoding="utf-8", newline="") as arq:
        linhas = [r for r in csv.DictReader(arq, delimiter=";") if papel in (None, r["papel"])]
    with open(sys.argv[2], "w", encoding="utf-8") as arq:
        arq.write(gerar(linhas))
    print(f"{len(linhas)} estações APRS -> {sys.argv[2]}")
