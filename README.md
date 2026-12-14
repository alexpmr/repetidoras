# PT2VHF Repetidoras

App Android (8.0 ou superior) do projeto PT2VHF para encontrar repetidoras de radioamador no Brasil a partir da sua
posição.

**Site:** https://www.pt2vhf.com/repetidoras

## Recursos da versão 0.2.1

- Lista das repetidoras ordenada pela distância até você, com rumo (N, NE, L…).
- Busca por indicativo, cidade ou frequência (ex.: `147.3` ou `439,1`).
- Filtros por banda (10 m, 6 m, 2 m, 1,25 m, 70 cm, 33 cm, 23 cm), estado, raio (10 a 500 km) e ligação via satélite.
- Detalhe com frequência de escuta e de transmissão, shift, potência, altura da antena, altitude, coordenadas e
  locator; copiar a frequência, compartilhar e abrir no app de mapas.
- Mapa (OpenStreetMap) com as repetidoras do filtro atual e a sua posição.
- Filtro por modo (FM, D-STAR), tom CTCSS e verificações no ar (LABRE-DF) quando conhecidos.
- Cadastro obrigatório do indicativo no primeiro uso (só o indicativo vai para o site, nunca a posição).
- Funciona sem internet: a base vai dentro do app (só o mapa precisa de internet).

## Base de dados

A base vem de `data/repetidoras.xlsx` (formato da Anatel: indicativo, frequências RX/TX da estação, potência, altura,
altitude, coordenadas, município e UF). Para atualizar:

```bash
pip install openpyxl
python3 scripts/planilha_para_json.py
```

O script converte as coordenadas `09S350136` (graus, minutos, segundos e centésimos), corrige frequências digitadas em
kHz e avisa e corrige latitude/longitude trocadas ou hemisfério errado.

## Compilar

```bash
./gradlew testDebugUnitTest assembleDebug
```

O GitHub Actions roda os testes e compila o código a cada push e pull request. O AAB da Google Play sai só em
commit `release:` na `main`, em execução manual ou em PR cujo título começa com `release:`, e fica numa pré-release
do GitHub.
