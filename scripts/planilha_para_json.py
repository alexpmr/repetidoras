#!/usr/bin/env python3
"""Converte data/repetidoras.xlsx (export no formato da Anatel) em app/src/main/assets/repetidoras.json.

Uso: python3 scripts/planilha_para_json.py [entrada.xlsx] [saida.json]
Requer: pip install openpyxl
"""
import csv
import json
import re
import sys
from pathlib import Path

import openpyxl

RAIZ = Path(__file__).resolve().parent.parent
ENTRADA = Path(sys.argv[1]) if len(sys.argv) > 1 else RAIZ / "data" / "repetidoras.xlsx"
COMPLEMENTOS = RAIZ / "data" / "complementos.csv"
DSTAR = RAIZ / "data" / "dstar_rpt.csv"
LABREDF = RAIZ / "data" / "labredf.csv"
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


def aplicar_complementos(saida, avisos):
    """Junta data/complementos.csv (tom, modo e repetidoras de outras fontes, como arquivos do CHIRP) sem repetir.

    Uma linha completa a repetidora da base que tiver a mesma UF, a mesma frequência de escuta e o mesmo shift.
    Sem correspondência, a linha vira repetidora nova se tiver nome (indicativo) e posição.
    """
    with open(COMPLEMENTOS, encoding="utf-8") as f:
        for c in csv.DictReader(f):
            escuta, shift = float(c["escuta"]), float(c["shift"])
            tom = float(c["tom"]) if c["tom"] else None
            modo = c["modo"] or None
            iguais = [r for r in saida if r["uf"] == c["uf"] and abs(r["tx"] - escuta) < 0.0005
                      and abs((r["rx"] - r["tx"]) - shift) < 0.0005]
            if iguais:
                for r in iguais:
                    if tom is not None:
                        r["tom"] = tom
                    if modo:
                        r["modo"] = modo
                    r["fonte"] = c["fonte"]
                continue
            if c["indicativo"] and c["lat"] and c["lon"]:
                saida.append({
                    "id": c["indicativo"], "indicativo": c["indicativo"],
                    "rx": round(escuta + shift, 5), "tx": escuta, "satelite": False,
                    "potencia": None, "altura": None, "altitude": None,
                    "lat": float(c["lat"]), "lon": float(c["lon"]),
                    "cidade": c["cidade"], "uf": c["uf"], "tom": tom, "modo": modo, "fonte": c["fonte"],
                })
                avisos.append(f"complemento {escuta} ({c['uf']}): repetidora nova ({c['indicativo']})")
            else:
                avisos.append(f"complemento {escuta} ({c['uf']}): sem repetidora correspondente, ignorado")


def distancia_km(lat1, lon1, lat2, lon2):
    import math
    p = math.pi / 180
    a = 0.5 - math.cos((lat2 - lat1) * p) / 2 + math.cos(lat1 * p) * math.cos(lat2 * p) * (1 - math.cos((lon2 - lon1) * p)) / 2
    return 12742 * math.asin(math.sqrt(a))


# Frequências que não existem, confirmadas pelo Alex: (indicativo, escuta em MHz)
REMOVER = {("PT2RPT", 439.875), ("PT2RPT", 439.9)}  # na banda de 70 cm a PT2RPT é só a 439,850 (15/12)

# Erros de digitação de indicativo no dstar.com.br, confirmados pelo Alex: (indicativo, UF) -> correto
CORRECOES_DSTAR = {("PT2GPE", "DF"): "PT2GPF"}  # 147,21 em Brasília é a PT2GPF da Anatel (15/12)


def aplicar_dstar(saida, avisos):
    """Mescla data/dstar_rpt.csv (lista do dstar.com.br): completa tom e modo (FM / D-STAR) das repetidoras
    já existentes e inclui as que faltam. Casa pelo indicativo + frequência de escuta; sem indicativo,
    por UF + escuta + shift quando houver uma única candidata. Nunca sobrescreve tom já conhecido."""
    linhas = []
    with open(DSTAR, encoding="utf-8") as f:
        for linha in f:
            if not linha.strip() or linha.startswith("#"):
                continue
            uf, cidade, _sub, ind, escuta, shift, modo, tom, lat, lon = linha.rstrip("\n").split(";")
            try:
                escuta = float(escuta)
                shift = float(shift) if shift[:1] in "+-" else 0.0
                lat, lon = float(lat), float(lon)
            except ValueError:
                continue
            partes = ind.split()
            if partes and (partes[0], uf) in CORRECOES_DSTAR:
                partes[0] = CORRECOES_DSTAR[(partes[0], uf)]
            # "PT2MTD C" = módulo D-STAR da mesma estação; "PY2APU 3" = outra estação do mesmo indicativo
            sufixo = partes[1] if len(partes) > 1 and not (len(partes[1]) == 1 and partes[1].isalpha()) else ""
            linhas.append({"uf": uf, "cidade": cidade, "ind": partes[0] if partes else "", "sufixo": sufixo,
                           "escuta": escuta, "shift": shift, "dstar": modo == "D",
                           "tom": float(tom[1:]) if tom else None, "lat": lat, "lon": lon})

    def junta_modo(atual, dstar):
        modos = [m for m in (atual or "").split(" + ") if m]
        novo = "D-STAR" if dstar else "FM"
        if novo not in modos:
            modos.append(novo)
        return " + ".join(sorted(modos, key=lambda m: m != "FM"))

    base = list(saida)  # só casa com o que veio da Anatel/complementos
    usadas = set()
    novas = completadas = conflitos = 0
    for d in linhas:
        if d["ind"] and not d["sufixo"]:
            iguais = [r for r in base if r["indicativo"] == d["ind"] and abs(r["tx"] - d["escuta"]) < 0.0005]
        elif d["sufixo"]:
            # estações numeradas: casa com a mais próxima ainda não usada, até 50 km
            cands = [r for r in base if r["indicativo"] == d["ind"] and abs(r["tx"] - d["escuta"]) < 0.0005
                     and id(r) not in usadas and distancia_km(r["lat"], r["lon"], d["lat"], d["lon"]) < 50]
            cands.sort(key=lambda r: distancia_km(r["lat"], r["lon"], d["lat"], d["lon"]))
            iguais = cands[:1]
            usadas.update(id(r) for r in iguais)
        else:
            iguais = [r for r in base if r["uf"] == d["uf"] and abs(r["tx"] - d["escuta"]) < 0.0005
                      and abs((r["rx"] - r["tx"]) - d["shift"]) < 0.0005]
            if len(iguais) != 1:
                continue
        if iguais:
            for r in iguais:
                r["_dstar"] = True
                r["modo"] = junta_modo(r.get("modo"), d["dstar"])
                if d["tom"] is not None and not r.get("_sem_tom"):
                    if r.get("tom") is None:
                        r["tom"] = d["tom"]
                    elif abs(r["tom"] - d["tom"]) > 0.05:
                        conflitos += 1
                        avisos.append(f"dstar {r['indicativo']} {r['tx']}: tom {d['tom']} difere do conhecido {r['tom']}, mantido")
            completadas += 1
            continue
        if not d["ind"] or not no_brasil(d["lat"], d["lon"]):
            continue
        novo_id = d["ind"] + (f"-{d['sufixo']}" if d["sufixo"] else "") + "-DSTAR"
        mesma = [r for r in saida if r["id"] == novo_id and abs(r["tx"] - d["escuta"]) < 0.0005]
        if mesma:
            mesma[0]["modo"] = junta_modo(mesma[0].get("modo"), d["dstar"])
            if mesma[0].get("tom") is None and d["tom"] is not None:
                mesma[0]["tom"] = d["tom"]
            continue
        saida.append({
            "id": novo_id, "indicativo": d["ind"],
            "rx": round(d["escuta"] + d["shift"], 5), "tx": d["escuta"], "satelite": False,
            "potencia": None, "altura": None, "altitude": None, "lat": d["lat"], "lon": d["lon"],
            "cidade": d["cidade"], "uf": d["uf"], "tom": d["tom"],
            "modo": "D-STAR" if d["dstar"] else "FM", "fonte": "dstar.com.br; posição aproximada",
        })
        novas += 1
    avisos.append(f"dstar.com.br: {completadas} completadas, {novas} novas, {conflitos} tons divergentes mantidos")


def grid_para_latlon(grid):
    """Centro do quadrado Maidenhead (4 ou 6 caracteres), ex.: GH64cg."""
    g = grid.strip()
    if len(g) < 4:
        return None
    lon = (ord(g[0].upper()) - 65) * 20 - 180 + int(g[2]) * 2
    lat = (ord(g[1].upper()) - 65) * 10 - 90 + int(g[3])
    if len(g) >= 6:
        lon += (ord(g[4].lower()) - 97) * 5 / 60 + 2.5 / 60
        lat += (ord(g[5].lower()) - 97) * 2.5 / 60 + 1.25 / 60
    else:
        lon, lat = lon + 1, lat + 0.5
    return round(lat, 5), round(lon, 5)


def aplicar_labredf(saida, avisos):
    """Mescla data/labredf.csv (LABRE-DF): tom, data e autor da última verificação "no ar" e,
    para quem não tem indicativo na Anatel, posição pelo grid. Casa por indicativo + escuta,
    ou por UF + escuta + shift. Em divergência de tom, a LABRE-DF prevalece."""
    with open(LABREDF, encoding="utf-8") as f:
        linhas = [l.rstrip("\n").split(";") for l in f if l.strip() and not l.startswith("#")]
    novas = completadas = 0
    for ind, uf, cidade, escuta, shift, tom, obs, grid, quando, quem in linhas:
        escuta, shift = float(escuta), float(shift)
        tom = float(tom) if tom else None
        iguais = [r for r in saida if abs(r["tx"] - escuta) < 0.0005 and (
            r["indicativo"] == ind if ind else r["uf"] == uf and abs((r["rx"] - r["tx"]) - shift) < 0.0005)]
        if not iguais:
            pos = grid_para_latlon(grid) if grid else None
            if not ind or not pos:
                avisos.append(f"labredf {ind or '?'} {escuta}: sem correspondência nem posição, ignorada")
                continue
            iguais = [{"id": ind + "-LABREDF", "indicativo": ind, "rx": round(escuta + shift, 5), "tx": escuta,
                       "satelite": False, "potencia": None, "altura": None, "altitude": None,
                       "lat": pos[0], "lon": pos[1], "cidade": cidade, "uf": uf, "tom": None, "modo": "FM",
                       "fonte": "LABRE-DF; posição pelo grid"}]
            saida.append(iguais[0])
            novas += 1
        else:
            completadas += 1
        for r in iguais:
            r["_labre"] = True
            r["modo"] = r.get("modo") or "FM"
            if tom is None and quando:
                r["_sem_tom"] = True  # verificada sem subtom: outras fontes não preenchem
            if tom is not None:
                if r.get("tom") is None:
                    r["tom"] = tom
                elif abs(r["tom"] - tom) > 0.05:
                    # a LABRE-DF prevalece (decisão do Alex, 14/12): é verificada pelos colegas
                    avisos.append(f"labredf {r['indicativo']} {r['tx']}: tom {r['tom']} trocado por {tom} (LABRE-DF prevalece)")
                    r["tom"] = tom
            if obs:
                r["obs"] = obs
            if quando:
                r["verificada_em"] = quando
                r["verificada_por"] = quem or None
            if not ind and grid and r.get("fonte", "").endswith("posição aproximada"):
                r["lat"], r["lon"] = grid_para_latlon(grid)
                r["cidade"] = cidade
    avisos.append(f"LABRE-DF: {completadas} completadas, {novas} novas")


def prioridade(r):
    """LABRE-DF (verificada pelos colegas) > dstar.com.br > Anatel (decisão do Alex, 14/12)."""
    if r["id"].endswith("-LABREDF") or r.get("verificada_em"):
        return 3
    if r["id"].endswith("-DSTAR"):
        return 2
    return 1


def mesma_estacao(a, b):
    """Mesmo indicativo e mesmo par de frequências (até 10 kHz de diferença, ou escuta/transmissão
    invertidas, erro comum na planilha), no mesmo lugar. Entre fontes diferentes aceita até 30 km
    (posição do dstar é aproximada); na mesma fonte, só a mesma posição (linha repetida)."""
    if not a["indicativo"] or a["indicativo"] != b["indicativo"]:
        return False
    perto = lambda x, y: abs(x - y) < 0.0105
    freq = (perto(a["tx"], b["tx"]) and perto(a["rx"], b["rx"])) or (perto(a["tx"], b["rx"]) and perto(a["rx"], b["tx"]))
    if not freq:
        return False
    limite = 1 if prioridade(a) == prioridade(b) else 30
    return distancia_km(a["lat"], a["lon"], b["lat"], b["lon"]) < limite


def juntar(a, b):
    """Junta b em a (a fica). Frequências, tom e modo vêm da fonte de maior prioridade;
    posição e dados da estação, do registro com posição exata (Anatel)."""
    alta, baixa = (a, b) if prioridade(a) >= prioridade(b) else (b, a)
    if prioridade(alta) > prioridade(baixa):
        for c in ("tx", "rx"):
            a[c] = alta[c]
        if alta.get("tom") is not None or alta.get("_sem_tom"):
            a["tom"] = alta.get("tom")
        for c in ("verificada_em", "verificada_por", "obs"):
            if alta.get(c):
                a[c] = alta[c]
    if a.get("tom") is None and b.get("tom") is not None and not alta.get("_sem_tom"):
        a["tom"] = b["tom"]
    modos = [m for x in (a, b) for m in (x.get("modo") or "").split(" + ") if m]
    if modos:
        a["modo"] = " + ".join(sorted(dict.fromkeys(modos), key=lambda m: m != "FM"))
    if "posição" in (a.get("fonte") or "") and "posição" not in (b.get("fonte") or ""):
        for c in ("id", "lat", "lon", "cidade", "potencia", "altura", "altitude"):
            a[c] = b.get(c)
        a.pop("fonte", None)
    b["_removida"] = True


BANDAS = [(28, 29.7), (50, 54), (144, 148), (220, 225), (430, 440), (902, 928), (1240, 1300)]


def banda(f):
    return next((i for i, (lo, hi) in enumerate(BANDAS) if lo <= f <= hi), None)


def remover_duplicatas(saida, avisos):
    """Junta repetidoras repetidas (mesma estação vinda de fontes diferentes). Fica o registro com posição
    exata (Anatel), com frequências, tom e modo da fonte de maior prioridade (LABRE-DF > dstar > Anatel)."""
    removidas, duvidas = [], []
    for i, a in enumerate(saida):
        if a.get("_removida"):
            continue
        for b in saida[i + 1:]:
            if not b.get("_removida") and mesma_estacao(a, b):
                juntar(a, b)
                removidas.append(f"{b['id']} {b['tx']}")
    # Repetidora que só o dstar ou a LABRE-DF tem, com o mesmo indicativo e na mesma banda de uma da
    # Anatel a até 30 km que nenhuma outra linha dessa fonte casou: é a mesma, com frequência diferente
    # (decisão do Alex, 15/12). Com mais de uma candidata, não junta e avisa.
    for nova in [r for r in saida if r["id"].endswith(("-DSTAR", "-LABREDF")) and not r.get("_removida")]:
        marca = "_dstar" if nova["id"].endswith("-DSTAR") else "_labre"
        cands = [r for r in saida if r is not nova and not r.get("_removida") and not r.get(marca)
                 and not r["id"].endswith(("-DSTAR", "-LABREDF")) and r["indicativo"] == nova["indicativo"]
                 and banda(r["tx"]) is not None and banda(r["tx"]) == banda(nova["tx"])
                 and distancia_km(r["lat"], r["lon"], nova["lat"], nova["lon"]) < 30]
        if len(cands) == 1:
            r = cands[0]
            r[marca] = True
            removidas.append(f"{nova['id']} {nova['tx']} -> {r['id']} {r['tx']}")
            juntar(r, nova)
        elif cands:
            duvidas.append(f"{nova['id']} {nova['tx']} ({len(cands)} candidatas)")
    saida[:] = [r for r in saida if not r.get("_removida")]
    avisos.append(f"duplicatas: {len(removidas)} juntadas ({', '.join(removidas)})")
    if duvidas:
        avisos.append(f"duplicatas não juntadas, mais de uma candidata: {', '.join(duvidas)}")

# Repetidoras licenciadas na Anatel (tabela anatel_radioamador) que não estão na planilha. Sem coordenadas na Anatel:
# posição no centro da cidade, marcada como aproximada. (indicativo, rx da estação, tx da estação, lat, lon, cidade, UF)
EXTRAS_ANATEL = [
    ("PY6TXF", 146.25, 146.85, -17.5399, -39.7419, "Teixeira de Freitas", "BA"),  # licenciada em 07/2026
]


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

    for ind, rx, tx, lat, lon, cidade, uf in EXTRAS_ANATEL:
        if not any(r["indicativo"] == ind and abs(r["tx"] - tx) < 0.0005 for r in saida):
            saida.append({"id": ind + "-ANATEL", "indicativo": ind, "rx": rx, "tx": tx, "satelite": False,
                          "potencia": None, "altura": None, "altitude": None, "lat": lat, "lon": lon,
                          "cidade": cidade, "uf": uf, "fonte": "Anatel; posição aproximada"})

    if COMPLEMENTOS.exists():
        aplicar_complementos(saida, avisos)
    if LABREDF.exists():
        aplicar_labredf(saida, avisos)
    if DSTAR.exists():
        aplicar_dstar(saida, avisos)
    remover_duplicatas(saida, avisos)
    antes = len(saida)
    saida[:] = [r for r in saida if (r["indicativo"], round(r["tx"], 4)) not in REMOVER]
    avisos.append(f"removidas por correção manual: {antes - len(saida)}")

    for r in saida:
        r["modo"] = r.get("modo") or "FM"  # sem modo indicado = FM (decisão do Alex, 15/12)
        if "D-STAR" in r["modo"]:
            r["modo"] = "D-STAR"  # "FM + D-STAR" fica só D-STAR (decisão do Alex, 15/12)
        for c in ("_sem_tom", "_dstar", "_labre"):
            r.pop(c, None)
    SAIDA.parent.mkdir(parents=True, exist_ok=True)
    SAIDA.write_text(json.dumps({"fonte": ENTRADA.name, "repetidoras": saida}, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    for a in avisos:
        print("Aviso:", a)
    print(f"{len(saida)} repetidoras gravadas em {SAIDA} ({ignoradas} linhas ignoradas)")


if __name__ == "__main__":
    main()
