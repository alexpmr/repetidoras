#!/usr/bin/env python3
"""Converte data/repetidoras.xlsx (export no formato da Anatel) em app/src/main/assets/repetidoras.json.

Uso: python3 scripts/planilha_para_json.py [entrada.xlsx] [saida.json] [--reconstruir]

Sem --reconstruir, mantém a base atual (JSON do git HEAD) e só acrescenta repetidoras novas das fontes
(regra do Alex, 16/12). --reconstruir refaz tudo das fontes.
Requer: pip install openpyxl
"""
import csv
import json
import re
import sys
from pathlib import Path

ARGS = [a for a in sys.argv[1:] if not a.startswith("--")]

import openpyxl

RAIZ = Path(__file__).resolve().parent.parent
ENTRADA = Path(ARGS[0]) if len(ARGS) > 0 else RAIZ / "data" / "repetidoras.xlsx"
COMPLEMENTOS = RAIZ / "data" / "complementos.csv"
DSTAR = RAIZ / "data" / "dstar_rpt.csv"
LABREDF = RAIZ / "data" / "labredf.csv"
ANATEL = RAIZ / "data" / "anatel_repetidoras.csv"
DECISOES = RAIZ / "data" / "decisoes_anatel.csv"
SAIDA = Path(ARGS[1]) if len(ARGS) > 1 else RAIZ / "app" / "src" / "main" / "assets" / "repetidoras.json"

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
REMOVER = {("PT2RPT", 439.875), ("PT2RPT", 439.9),  # na banda de 70 cm a PT2RPT é só a 439,850 (15/12)
           ("PP2EMC", 147.33)}  # 147,33 de Luziânia/GO é a PP2ECM do Rodeador/DF (Alex, 16/12)

# Erros de digitação de indicativo no dstar.com.br, confirmados pelo Alex: (indicativo, UF) -> correto
CORRECOES_DSTAR = {("PT2GPE", "DF"): "PT2GPF"}  # 147,21 em Brasília é a PT2GPF da Anatel (15/12)


# Repetidoras que mudaram de indicativo na Anatel, confirmadas pelo Alex (25/12): (antigo, escuta em MHz) -> novo.
# Vale para a base e para as fontes, que ainda podem trazer o antigo (dstar.com.br, planilha).
INDICATIVO_NOVO = {("PP1MUQ", 145.37): "PP1MQI", ("PP1VHF", 146.69): "PP1ODD", ("PY2KKK", 147.0): "PR2FBI",
                   ("PY2KKK", 439.5): "PR2FBI", ("PY2KGI", 146.97): "PY2KOV", ("PY2KGI", 439.975): "PY2KOM",
                   ("PY2DPN", 146.69): "PY2PNA"}


def aplicar_indicativo_novo(reps):
    for r in reps:
        r["indicativo"] = INDICATIVO_NOVO.get((r["indicativo"], round(r["tx"], 4)), r["indicativo"])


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
                if d["tom"] is not None:  # dstar > LABRE-DF > Anatel (Alex, 16/12)
                    if r.get("tom") is not None and abs(r["tom"] - d["tom"]) > 0.05:
                        conflitos += 1
                        avisos.append(f"dstar {r['indicativo']} {r['tx']}: tom {r['tom']} trocado por {d['tom']}")
                    r["tom"] = d["tom"]
                    r.pop("_sem_tom", None)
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
    avisos.append(f"dstar.com.br: {completadas} completadas, {novas} novas, {conflitos} tons trocados pelo do dstar")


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


def fonte(r):
    """Tom: 3 = dstar.com.br, 2 = LABRE-DF (ou verificada pelos colegas), 1 = Anatel (Alex, 16/12: dstar > LABRE > Anatel)."""
    if r["id"].endswith("-DSTAR") or r.get("_dstar"):
        return 3
    if r["id"].endswith("-LABREDF") or r.get("verificada_em"):
        return 2
    return 1


def prioridade_freq(r):
    """Frequências: dstar.com.br > LABRE-DF > Anatel (decisão do Alex, 16/12; substitui Anatel > LABRE > dstar)."""
    if r["id"].endswith("-DSTAR"):
        return 3
    return 2 if r["id"].endswith("-LABREDF") else 1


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
    limite = 1 if a["id"].endswith(("-DSTAR", "-LABREDF")) == b["id"].endswith(("-DSTAR", "-LABREDF")) and fonte(a) == fonte(b) else 30
    return distancia_km(a["lat"], a["lon"], b["lat"], b["lon"]) < limite


def juntar(a, b):
    """Junta b em a (a fica). Frequências e tom da fonte de maior prioridade (dstar > LABRE-DF > Anatel, decisão do
    Alex de 16/12); aferição de quem tiver (LABRE-DF); posição e dados da estação,
    do registro com posição exata (Anatel)."""
    if prioridade_freq(b) > prioridade_freq(a):
        a["tx"], a["rx"] = b["tx"], b["rx"]
    tom_alta, tom_baixa = (a, b) if fonte(a) >= fonte(b) else (b, a)
    if fonte(tom_alta) > fonte(tom_baixa) and (tom_alta.get("tom") is not None or tom_alta.get("_sem_tom")):
        a["tom"] = tom_alta.get("tom")
    for c in ("verificada_em", "verificada_por", "obs"):  # aferição de quem tiver (LABRE-DF)
        quem = tom_alta if tom_alta.get(c) else tom_baixa
        if quem.get(c):
            a[c] = quem[c]
    if a.get("tom") is None and b.get("tom") is not None and not tom_alta.get("_sem_tom"):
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
    exata (Anatel), com frequências da Anatel > LABRE-DF > dstar e tom/modo da LABRE-DF > dstar."""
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

# Deslocamentos usuais (MHz) por banda, para reconhecer um par válido (0 = simplex/cross-band não se checa aqui)
DESLOCAMENTOS = {0: (0.1,), 1: (0.5, 1.0, 1.6, 2.0), 2: (0.6, 0.0), 3: (1.6,), 4: (5.0, 0.0), 5: (25.0,), 6: (12.0, 20.0, 28.0)}


def numeros_anatel(texto):
    """'1.287,600 / 1.275,600 MHz' -> (1287.6, 1275.6), na ordem em que vieram; None se não ler."""
    try:
        a, b = (float(x.strip().replace(".", "").replace(",", "."))
                for x in texto.replace("MHz", "").replace('"', "").split("/"))
    except ValueError:
        return None
    if min(a, b) < 1:  # "0,147 / 0,146": valor em GHz sem precisão, não dá para saber a frequência
        return None
    return tuple(round(x * 1000 if x < 2 else x, 4) for x in (a, b))  # 23 cm em GHz: 1,287 -> 1287


def par_anatel(texto):
    """'147,360 / 147,960' -> (saída, entrada) da repetidora, ou None se o par não fizer sentido (banda ou
    deslocamento fora do usual). A ordem é corrigida pelo plano de banda (a Anatel às vezes inverte)."""
    n = numeros_anatel(texto)
    if not n:
        return None
    a, b = n
    ba, bb = banda(a), banda(b)
    if ba is None or ba != bb or not any(abs(abs(a - b) - d) < 0.001 for d in DESLOCAMENTOS[ba]):
        return None
    if ba == 4 and a < b or ba == 2 and abs(a - b) > 0.001 and not (145.2 <= a <= 145.5 or 146.6 <= a <= 147.4):
        a, b = b, a  # saída de 70 cm é a mais alta; em 2 m a saída fica em 145,2-145,5 ou 146,6-147,4
    return a, b


def sem_acento(s):
    import unicodedata
    return unicodedata.normalize("NFD", s).encode("ascii", "ignore").decode().lower()


def nome_igual(curto, longo):
    """'Jab. Guararapes' e 'Bom Jd da Serra' são 'Jaboatão dos Guararapes' e 'Bom Jardim da Serra'."""
    tira = lambda s: [w for w in sem_acento(s).replace(".", " ").replace("-", " ").replace("'", " ").split()
                      if w not in ("de", "do", "da", "dos", "das", "d")]
    def abrev(x, y):  # letras de x, em ordem, dentro de y, começando pela mesma
        if not x or x[0] != y[0]:
            return False
        it = iter(y)
        return all(ch in it for ch in x)
    c, l = tira(curto), tira(longo)
    return len(c) == len(l) and all(abrev(x, y) for x, y in zip(c, l))


def aplicar_anatel(saida, avisos):
    """Anatel como fonte primária de frequência e cidade (decisão do Alex, 15/12), pelo extrato dos dados abertos
    (data/anatel_repetidoras.csv). Corrige só o que é seguro; o resto vira aviso para decisão do Alex:
    - par igual ao da Anatel com saída/entrada invertidas: desinverte;
    - mesma saída e entrada diferente: usa a entrada da Anatel;
    - uma só repetidora nossa e uma só da Anatel sem par, na mesma banda (ou a nossa fora de banda) e na mesma
      cidade: usa a frequência da Anatel, menos se a nossa foi aferida no ar pela LABRE-DF;
    - cidade abreviada ou sem acento: nome da Anatel. Cidade diferente não muda (a posição é a da planilha)."""
    anatel = {}
    with ANATEL.open(encoding="utf-8") as f:
        for l in csv.DictReader(f, delimiter=";"):
            anatel.setdefault(l["indicativo"], []).append(l)
    corrigidas, duvidas, cidades, ilegiveis = [], [], [], 0
    perto = lambda x, y: abs(x - y) < 0.0006
    cidade_ok = lambda r, l: l["uf"].upper() == r["uf"] and (
        sem_acento(l["municipio"]) == sem_acento(r["cidade"]) or nome_igual(r["cidade"], l["municipio"]))
    for ind, linhas in anatel.items():
        # a Anatel é a última fonte (Alex, 16/12): não corrige o que veio do dstar ou da LABRE-DF
        nossas = [r for r in saida if r["indicativo"] == ind and not (r.get("_dstar") or r.get("_labre")
                                                                      or r["id"].endswith(("-DSTAR", "-LABREDF")))]
        if not nossas:
            continue
        pares, brutos = [], []  # (saída, entrada, linha)
        for l in linhas:
            for txt in filter(None, (x.strip() for x in l["frequencias"].split(";"))):
                p, n = par_anatel(txt), numeros_anatel(txt)
                if p:
                    pares.append((*p, l))
                elif n:
                    brutos.append((*n, l))
                else:
                    ilegiveis += 1
        livres, casadas, sem_par = list(pares), {}, []
        # 1ª passada: mesmo par e mesma cidade (indicativo com repetidoras em várias cidades); 2ª: o resto
        for r in nossas:
            p = next((p for p in livres if perto(p[0], r["tx"]) and perto(p[1], r["rx"]) and cidade_ok(r, p[2])), None)
            if p:
                livres.remove(p)
                casadas[id(r)] = p[2]
        for r in nossas:
            if id(r) in casadas:
                continue
            livres.sort(key=lambda p: not cidade_ok(r, p[2]))
            iguais = lambda p: perto(p[0], r["tx"]) and perto(p[1], r["rx"])
            p = next((p for p in livres if iguais(p)), None) \
                or next((p for p in livres if perto(p[1], r["tx"]) and perto(p[0], r["rx"])), None) \
                or next((p for p in livres if perto(p[0], r["tx"])), None)
            if p:
                livres.remove(p)
                casadas[id(r)] = p[2]
                if not iguais(p):
                    corrigidas.append(f"{ind} {r['tx']}/{r['rx']} -> {p[0]}/{p[1]}")
                    r["tx"], r["rx"] = p[0], p[1]
                continue
            b = next((b for b in brutos if (perto(b[0], r["tx"]) and perto(b[1], r["rx"]))
                      or (perto(b[1], r["tx"]) and perto(b[0], r["rx"]))), None)
            if b:  # par fora do usual (cross-band, satélite), igual ao nosso: nada a corrigir
                casadas[id(r)] = b[2]
                continue
            sem_par.append(r)
        for r in sem_par:
            b = banda(r["tx"])
            cands = [p for p in livres if (b is None or banda(p[0]) == b) and cidade_ok(r, p[2])]
            outras = [x for x in sem_par if b is not None and banda(x["tx"]) == b]
            if len(cands) == 1 and (b is None or len(outras) == 1):
                p = cands[0]
                if r.get("verificada_em"):
                    duvidas.append(f"{ind} {r['tx']}/{r['rx']} {r['cidade']}/{r['uf']}: aferida no ar pela LABRE-DF; Anatel {p[0]}/{p[1]}")
                    continue
                livres.remove(p)
                casadas[id(r)] = p[2]
                corrigidas.append(f"{ind} {r['tx']}/{r['rx']} -> {p[0]}/{p[1]}")
                r["tx"], r["rx"] = p[0], p[1]
            else:
                mesmas = [p for p in livres + [(*x[:2], x[2]) for x in brutos] if b is None or banda(p[0]) == b]
                if mesmas:
                    duvidas.append(f"{ind} {r['tx']}/{r['rx']} {r['cidade']}/{r['uf']}: Anatel "
                                   + ", ".join(f"{p[0]}/{p[1]} {p[2]['municipio']}/{p[2]['uf']}" for p in mesmas))
        for r in nossas:
            l = casadas.get(id(r))
            if not l or not l["municipio"] or (l["uf"].upper() == r["uf"] and l["municipio"] == r["cidade"]):
                continue
            if cidade_ok(r, l):
                cidades.append(f"{ind} {r['cidade']} -> {l['municipio']}")
                r["cidade"] = l["municipio"]
            else:
                duvidas.append(f"{ind} {r['tx']}/{r['rx']} {r['cidade']}/{r['uf']}: Anatel diz {l['municipio']}/{l['uf']}")
    avisos.append(f"Anatel: {len(corrigidas)} frequências corrigidas ({', '.join(corrigidas)})")
    avisos.append(f"Anatel: {len(cidades)} nomes de cidade completados ({', '.join(cidades)})")
    avisos.append(f"Anatel: {ilegiveis} frequências ilegíveis no arquivo da Anatel (ex.: 0,147 / 0,146), ignoradas")
    avisos.append(f"Anatel: {len(duvidas)} divergências para o Alex decidir: " + " | ".join(duvidas))


# Repetidoras licenciadas na Anatel (tabela anatel_radioamador) que não estão na planilha. Sem coordenadas na Anatel:
# posição no centro da cidade, marcada como aproximada. (indicativo, rx da estação, tx da estação, lat, lon, cidade, UF)
def base_anterior():
    """Repetidoras do JSON do último commit (git HEAD): a base atual. Vazio se não houver."""
    import subprocess
    try:
        rel = SAIDA.resolve().relative_to(RAIZ)
        txt = subprocess.run(["git", "-C", str(RAIZ), "show", f"HEAD:{rel.as_posix()}"], capture_output=True,
                             check=True, text=True).stdout
        return json.loads(txt)["repetidoras"]
    except (subprocess.CalledProcessError, ValueError, OSError):
        return []


CONFLITOS = RAIZ / "data" / "conflitos.csv"


def salvar_conflitos(conflitos, avisos):
    """Frequência diferente entre a base e as fontes, para o Alex escolher à mão (16/12). Tira os já decididos."""
    decididos = set()
    if DECISOES.exists():
        with open(DECISOES, encoding="utf-8") as f:
            for d in csv.DictReader([l for l in f if not l.startswith("#")], delimiter=";"):
                for tx, cid in ((d["tx"], d["cidade"]), (d.get("novo_tx") or d["tx"], d.get("nova_cidade") or d["cidade"])):
                    decididos.add((d["indicativo"], round(float(tx), 4), sem_acento(cid)))
    unicos = {}
    for c in conflitos:
        if ((c["indicativo"], round(c["base_tx"], 4), sem_acento(c["base_cidade"])) in decididos
                or (c["indicativo"], round(c["fonte_tx"], 4), sem_acento(c["fonte_cidade"])) in decididos
                or (c["indicativo"], round(c["fonte_tx"], 4)) in REMOVER):
            continue
        unicos[(c["indicativo"], c["base_tx"], c["base_cidade"], c["fonte_tx"], c["fonte_rx"])] = c
    cols = ["indicativo", "uf", "base_tx", "base_rx", "base_cidade", "fonte_tx", "fonte_rx", "fonte_cidade", "base_tom", "fonte_tom", "fonte", "km"]
    with open(CONFLITOS, "w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, cols, delimiter=";")
        w.writeheader()
        w.writerows(sorted(unicos.values(), key=lambda c: (c["uf"], c["indicativo"], c["base_tx"])))
    avisos.append(f"conflitos para o Alex escolher: {len(unicos)} (data/conflitos.csv)")


def nome_fonte(r):
    if r.get("_dstar") or r["id"].endswith("-DSTAR"):
        return "dstar.com.br"
    if r.get("_labre") or r["id"].endswith("-LABREDF"):
        return "LABRE-DF"
    return "Anatel"


def so_novas(base, saida, avisos):
    """Regra do Alex (16/12): a sincronização só acrescenta repetidoras novas; o que já está na base não muda.

    Nova = nenhuma da base com o mesmo indicativo, na mesma banda, a até 30 km. Correções e remoções de
    registros existentes só por decisão do Alex (decisoes_anatel.csv, REMOVER) ou pelos usuários no app.
    """
    conflitos = []
    for r in saida:
        perto = [b for b in base if b["indicativo"] == r["indicativo"] and banda(b["tx"]) == banda(r["tx"])
                 and distancia_km(b["lat"], b["lon"], r["lat"], r["lon"]) <= 30]
        if not perto:
            continue
        igual = [b for b in perto if abs(b["tx"] - r["tx"]) < 0.0005 and abs(b["rx"] - r["rx"]) < 0.0005]
        if igual:
            b = igual[0]
            if r.get("tom") is not None and b.get("tom") != r["tom"]:
                conflitos.append(dict(indicativo=r["indicativo"], uf=b["uf"], base_tx=b["tx"], base_rx=b["rx"],
                                      base_cidade=b["cidade"], fonte_tx=r["tx"], fonte_rx=r["rx"],
                                      fonte_cidade=r.get("cidade", ""), fonte=nome_fonte(r), km=0,
                                      base_tom=b.get("tom"), fonte_tom=r["tom"]))
            continue
        b = min(perto, key=lambda b: distancia_km(b["lat"], b["lon"], r["lat"], r["lon"]))
        conflitos.append(dict(indicativo=r["indicativo"], uf=b["uf"], base_tx=b["tx"], base_rx=b["rx"], base_cidade=b["cidade"],
                              fonte_tx=r["tx"], fonte_rx=r["rx"], fonte_cidade=r.get("cidade", ""),
                              fonte=nome_fonte(r), base_tom=b.get("tom"), fonte_tom=r.get("tom"),
                              km=round(distancia_km(b["lat"], b["lon"], r["lat"], r["lon"]), 1)))
    salvar_conflitos(conflitos, avisos)
    novas = [r for r in saida if banda(r["tx"]) is not None and banda(r["rx"]) is not None and not any(b["indicativo"] == r["indicativo"] and banda(b["tx"]) == banda(r["tx"])
                                         and distancia_km(b["lat"], b["lon"], r["lat"], r["lon"]) <= 30 for b in base)]
    for r in novas:
        avisos.append(f"nova: {r['indicativo']} {r['tx']} {r.get('cidade', '')}/{r.get('uf', '')} ({r.get('fonte') or r['id']})")
    avisos.append(f"base mantida: {len(base)}; novas: {len(novas)}")
    return [dict(b) for b in base] + novas


def aplicar_decisoes(saida, avisos, silencioso=False, acoes=None):
    """Aplica data/decisoes_anatel.csv: as escolhas do Alex nas divergências com a Anatel (16/12).

    Cada linha acha o nosso registro por indicativo, escuta (tx) e cidade e faz: remover; cidade (só o nome);
    frequencia (frequências e cidade da Anatel); incluir (nova repetidora da Anatel, com posição no centro da cidade);
    posicao (lat/lon corrigidas, ex.: latitude da planilha com 1 grau a mais, achado na lista PY4EVP de MG);
    tom (subtom em novo_tom). Em frequencia, novo_tom preenchido também troca o subtom.
    """
    with open(DECISOES, encoding="utf-8") as f:
        linhas = [l for l in f if not l.startswith("#")]
    for d in csv.DictReader(linhas, delimiter=";"):
        if acoes and d["acao"] not in acoes:
            continue
        tx = float(d["tx"])
        achados = [r for r in saida if r["indicativo"] == d["indicativo"] and abs(r["tx"] - tx) < 0.0005
                   and sem_acento(r["cidade"]) == sem_acento(d["cidade"])]
        if d["acao"] == "incluir":
            ntx, nrx = float(d["novo_tx"]), float(d["novo_rx"])
            if not any(r["indicativo"] == d["indicativo"] and abs(r["tx"] - ntx) < 0.0005 and abs(r["rx"] - nrx) < 0.0005
                       and sem_acento(r["cidade"]) == sem_acento(d["nova_cidade"]) for r in saida):
                saida.append({"id": d["indicativo"] + "-ANATEL", "indicativo": d["indicativo"], "rx": nrx, "tx": ntx,
                              "satelite": False, "potencia": None, "altura": None, "altitude": None,
                              "lat": float(d["lat"]), "lon": float(d["lon"]), "cidade": d["nova_cidade"], "uf": d["uf"],
                              "fonte": "Anatel; posição aproximada (centro da cidade)"})
            continue
        if not achados:
            if silencioso:
                continue
            avisos.append(f"decisão {d['acao']} {d['indicativo']} {tx} {d['cidade']}: registro não encontrado")
            continue
        for r in achados:
            if d["acao"] == "remover":
                saida.remove(r)
            elif d["acao"] == "cidade":
                r["cidade"] = d["nova_cidade"]
            elif d["acao"] == "frequencia":
                r["tx"], r["rx"], r["cidade"] = float(d["novo_tx"]), float(d["novo_rx"]), d["nova_cidade"]
                if d.get("novo_tom"):
                    r["tom"] = float(d["novo_tom"])
            elif d["acao"] == "tom":
                r["tom"] = float(d["novo_tom"])
            elif d["acao"] == "posicao":
                r["lat"], r["lon"] = float(d["lat"]), float(d["lon"])


MUNICIPIOS = RAIZ / "data" / "municipios_ibge.csv"


def anatel_novas(saida, avisos):
    """Repetidora da Anatel (qualquer situação: Alex, 16/12, "pode importar todas, mesmo as que não estão ativas.
    Nós faremos a validação") que não está na base entra, no centro da cidade (Alex, 16/12: "Se a labre, anatel
    ou dstar publicarem uma repetidora nova, absorva"). Já existe = mesmo indicativo e mesma saída, ou mesmo
    indicativo, banda e cidade."""
    centro = {}
    with MUNICIPIOS.open(encoding="utf-8") as f:
        for m in csv.DictReader([l for l in f if not l.startswith("#")], delimiter=";"):
            centro[(sem_acento(m["municipio"]), m["uf"])] = (float(m["lat"]), float(m["lon"]), m["municipio"])
    novas = []
    with ANATEL.open(encoding="utf-8") as f:
        for l in csv.DictReader(f, delimiter=";"):
            situacao = (l["status"] or "").strip() or "sem situação"
            for txt in filter(None, (x.strip() for x in l["frequencias"].split(";"))):
                par = par_anatel(txt)
                c = centro.get((sem_acento(l["municipio"]), l["uf"].upper()))
                if not par or not c:
                    continue
                tx, rx = par
                if any(r["indicativo"] == l["indicativo"] and (abs(r["tx"] - tx) < 0.0005 or (
                        banda(r["tx"]) == banda(tx) and sem_acento(r.get("cidade", "")) == sem_acento(l["municipio"])))
                       for r in saida):
                    continue
                irma = next((r for r in saida if r["indicativo"] == l["indicativo"]
                             and sem_acento(r.get("cidade", "")) == sem_acento(l["municipio"])), None)
                lat, lon = (irma["lat"], irma["lon"]) if irma else c[:2]  # outra banda da mesma estação: mesma posição
                r = {"id": l["indicativo"] + "-ANATEL", "indicativo": l["indicativo"], "rx": rx, "tx": tx,
                     "satelite": False, "potencia": None, "altura": None, "altitude": None, "lat": lat, "lon": lon,
                     "cidade": c[2], "uf": l["uf"].upper(),
                     "fonte": "Anatel" + ("; posição aproximada (centro da cidade)" if not irma or "posição aproximada" in irma.get("fonte", "") else "")
                     + ("" if situacao == "Ativa" else f"; licença {situacao.lower()} na Anatel")}
                saida.append(r)
                novas.append(f"{r['indicativo']} {tx} {c[2]}/{r['uf']} ({situacao})")
    avisos.append(f"Anatel: {len(novas)} repetidoras novas ({', '.join(novas)})")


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
    aplicar_indicativo_novo(saida)
    remover_duplicatas(saida, avisos)
    if ANATEL.exists():
        aplicar_anatel(saida, avisos)
        if MUNICIPIOS.exists():
            anatel_novas(saida, avisos)
    base = [] if "--reconstruir" in sys.argv else base_anterior()
    aplicar_indicativo_novo(base)
    if base:
        if DECISOES.exists():  # posição corrigida antes de comparar, senão o registro da fonte parece outra repetidora
            aplicar_decisoes(saida, avisos, silencioso=True, acoes={"posicao"})
        saida[:] = so_novas(base, saida, avisos)
    if DECISOES.exists():
        aplicar_decisoes(saida, avisos, silencioso=bool(base))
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
    for r in saida:  # regra do Alex (17/12/2026): satélite são todas as PY0, e só elas
        r["satelite"] = r["indicativo"].upper().startswith("PY0")
    SAIDA.write_text(json.dumps({"fonte": ENTRADA.name, "repetidoras": saida}, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    for a in avisos:
        print("Aviso:", a)
    print(f"{len(saida)} repetidoras gravadas em {SAIDA} ({ignoradas} linhas ignoradas)")


if __name__ == "__main__":
    main()
