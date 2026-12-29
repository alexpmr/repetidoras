#!/usr/bin/env python3
"""Gera data/anatel_repetidoras.csv com as estações tipo "Repetidora" licenciadas na Anatel.

Fonte: dados abertos da Anatel, estacoes_licenciadas.zip (Estacoes_Radioamador.csv). Só entram colunas da estação
(indicativo, frequências, município, UF, datas e status da licença); nome, CPF/CNPJ e Fistel ficam de fora.
A Anatel é a fonte primária para indicativo, frequências, cidade e UF (decisão do Alex, 15/12); o
planilha_para_json.py usa este extrato para corrigir a base. A Anatel não traz coordenadas, tom nem modo.
Uso: python3 scripts/anatel_repetidoras.py [estacoes_licenciadas.zip]   (sem argumento, baixa da Anatel)
"""
import csv
import io
import sys
import urllib.request
import zipfile
from pathlib import Path

URL = "https://www.anatel.gov.br/dadosabertos/paineis_de_dados/outorga_e_licenciamento/estacoes_licenciadas.zip"
SAIDA = Path(__file__).resolve().parent.parent / "data" / "anatel_repetidoras.csv"
CAMPOS = [("Indicativo", "indicativo"), ("Frequências de Operação da Estação", "frequencias"),
          ("Município da Estação", "municipio"), ("UF da Estação", "uf"),
          ("Data do Último Licenciamento", "ultimo_licenciamento"), ("Data de Validade da Estação", "validade"),
          ("Status da Validade", "status")]


def limpa(v):
    v = (v or "").strip()
    return "" if v == "N/I" else v


def main():
    if len(sys.argv) > 1:
        dados = Path(sys.argv[1]).read_bytes()
    else:
        with urllib.request.urlopen(URL, timeout=600) as r:
            dados = r.read()
    z = zipfile.ZipFile(io.BytesIO(dados))
    nome = next(n for n in z.namelist() if n.endswith("Estacoes_Radioamador.csv"))
    texto = io.TextIOWrapper(z.open(nome), encoding="utf-8-sig", newline="")
    linhas = []
    for l in csv.DictReader(texto, delimiter=";"):
        if limpa(l.get("Tipo de Estação")) != "Repetidora" or not limpa(l.get("Indicativo")):
            continue
        linhas.append({novo: limpa(l.get(velho)) for velho, novo in CAMPOS})
    linhas.sort(key=lambda r: (r["indicativo"], r["frequencias"], r["municipio"]))
    with SAIDA.open("w", encoding="utf-8", newline="") as f:
        w = csv.DictWriter(f, fieldnames=[n for _, n in CAMPOS], delimiter=";")
        w.writeheader()
        w.writerows(linhas)
    print(f"{len(linhas)} repetidoras da Anatel -> {SAIDA}")


if __name__ == "__main__":
    main()
