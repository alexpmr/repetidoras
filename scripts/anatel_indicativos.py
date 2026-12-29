#!/usr/bin/env python3
"""Gera banco/indicativos_anatel.sql com os indicativos de radioamador licenciados na Anatel.

Fonte: dados abertos da Anatel, estacoes_licenciadas.zip (arquivo Estacoes_Radioamador.csv, ~46 mil indicativos).
Só o indicativo vai para o banco (nada de nome, CPF ou endereço). A API usa a tabela para recusar indicativo
inexistente no cadastro (pedido do Alex, 15/12).
Uso: python3 scripts/anatel_indicativos.py [estacoes_licenciadas.zip]   (sem argumento, baixa da Anatel)
"""
import csv
import io
import re
import sys
import urllib.request
import zipfile
from datetime import date
from pathlib import Path

URL = "https://www.anatel.gov.br/dadosabertos/paineis_de_dados/outorga_e_licenciamento/estacoes_licenciadas.zip"
SAIDA = Path(__file__).resolve().parent.parent / "banco" / "indicativos_anatel.sql"
PADRAO = re.compile(r"^(P[P-Y]|Z[V-Z])[0-9][A-Z]{1,3}$")


def main():
    if len(sys.argv) > 1:
        dados = Path(sys.argv[1]).read_bytes()
    else:
        with urllib.request.urlopen(URL, timeout=600) as r:
            dados = r.read()
    z = zipfile.ZipFile(io.BytesIO(dados))
    nome = next(n for n in z.namelist() if n.endswith("Estacoes_Radioamador.csv"))
    texto = io.TextIOWrapper(z.open(nome), encoding="utf-8-sig", newline="")
    indicativos = sorted({(l.get("Indicativo") or "").strip().upper() for l in csv.DictReader(texto, delimiter=";")}
                         - {""})
    validos = [i for i in indicativos if PADRAO.match(i)]
    hoje = date.today().isoformat()
    partes = ["-- Gerado por scripts/anatel_indicativos.py; não editar à mão.", "SET NAMES utf8mb4;",
              "CREATE TABLE IF NOT EXISTS indicativos_anatel (\n  indicativo VARCHAR(12) NOT NULL PRIMARY KEY,\n"
              "  atualizado_em DATE NOT NULL\n) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;",
              "START TRANSACTION;", "DELETE FROM indicativos_anatel;"]
    for i in range(0, len(validos), 2000):
        partes.append("INSERT INTO indicativos_anatel (indicativo, atualizado_em) VALUES "
                      + ",".join(f"('{v}','{hoje}')" for v in validos[i:i + 2000]) + ";")
    partes.append("COMMIT;")
    SAIDA.write_text("\n".join(partes) + "\n", encoding="utf-8")
    print(f"{len(validos)} indicativos ({len(indicativos) - len(validos)} fora do padrão ignorados) -> {SAIDA}")


if __name__ == "__main__":
    main()
