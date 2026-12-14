#!/usr/bin/env python3
"""Converte data/repetidoras.xlsx (export no formato da Anatel) em app/src/main/assets/repetidoras.json.

Uso: python3 scripts/planilha_para_json.py [entrada.xlsx] [saida.json]
Requer: pip install openpyxl
"""
import json
import re
import sys
from pathlib import Path

import openpyxl

RAIZ = Path(__file__).resolve().parent.parent
ENTRADA = Path(sys.argv[1]) if len(sys.argv) > 1 else RAIZ / "data" / "repetidoras.xlsx"
SAIDA = Path(sys.argv[2]) if len(sys.argv) > 2 else RAIZ / "app" / "src" / "main" / "assets" / "repetidoras.json"

COORD = re.compile(r"^(\d{2,3})([NSEW])(\d{2})(\d{2})(\d{2})$")


def coord(texto):
    """'09S350136' -> -9.583711 (graus, minutos, segundos e centésimos de segundo)."""
    m = COORD.match(str(texto or "").strip().upper())
    if not m:
        return None
    g, h, mi, s, cs = m.groups()
    v = int(g) + int(mi) / 60 + (int(s) + int(cs) / 100) / 3600
    return round(-v if h in "SW" else v, 6)


def mhz(valor):
    """Frequência em MHz; corrige valores digitados em kHz (ex.: 29690 -> 29.69)."""
    try:
        f = float(valor)
    except (TypeError, ValueError):
        return None
    if f > 10000:
        f /= 1000
    return round(f, 5)


def no_brasil(lat, lon):
    return -34.0 <= lat <= 5.5 and -74.5 <= lon <= -28.5


def corrigir_posicao(ind, lat, lon, avisos):
    """Corrige erros comuns da planilha: latitude/longitude trocadas e hemisfério N no lugar de S."""
    if no_brasil(lat, lon):
        return lat, lon
    if no_brasil(lon, lat):
        avisos.append(f"{ind}: latitude e longitude trocadas")
        return lon, lat
    if no_brasil(-lat, lon):
        avisos.append(f"{ind}: latitude com N no lugar de S")
        return -lat, lon
    avisos.append(f"{ind}: posição fora do Brasil ({lat}, {lon}), mantida")
    return lat, lon


def numero(valor):
    try:
        return float(valor)
    except (TypeError, ValueError):
        return None


def main():
    ws = openpyxl.load_workbook(ENTRADA, read_only=True).active
    linhas = ws.iter_rows(values_only=True)
    cab = [str(c or "").strip() for c in next(linhas)]
    col = {nome: i for i, nome in enumerate(cab)}

    def campo(linha, nome):
        return linha[col[nome]] if nome in col else None

    saida, ignoradas, avisos = [], 0, []
    for linha in linhas:
        if not any(linha):
            continue
        ind = str(campo(linha, "Indicativo") or "").strip().upper()
        lat, lon = coord(campo(linha, "Latitude")), coord(campo(linha, "Longitude"))
        rx, tx = mhz(campo(linha, "Freq. RX")), mhz(campo(linha, "Freq. TX"))
        if not ind or lat is None or lon is None or rx is None or tx is None:
            ignoradas += 1
            continue
        lat, lon = corrigir_posicao(ind, lat, lon, avisos)
        saida.append({
            "id": ind,
            "indicativo": ind.split("-")[0],
            # Frequências do ponto de vista da estação: o radioamador escuta em "tx" e transmite em "rx".
            "rx": rx,
            "tx": tx,
            "satelite": str(campo(linha, "Com. via satélite") or "").strip().upper() == "S",
            "potencia": numero(campo(linha, "Pot. [W]")),
            "altura": numero(campo(linha, "Altura[m]")),
            "altitude": numero(campo(linha, "Altitude [m]")),
            "lat": lat,
            "lon": lon,
            "cidade": str(campo(linha, "Município Estação") or "").strip(),
            "uf": str(campo(linha, "UF Estação") or "").strip().upper(),
        })

    SAIDA.parent.mkdir(parents=True, exist_ok=True)
    SAIDA.write_text(json.dumps({"fonte": ENTRADA.name, "repetidoras": saida}, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    for a in avisos:
        print("Aviso:", a)
    print(f"{len(saida)} repetidoras gravadas em {SAIDA} ({ignoradas} linhas ignoradas)")


if __name__ == "__main__":
    main()
