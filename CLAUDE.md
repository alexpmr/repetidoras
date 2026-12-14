# CLAUDE.md

App Android (Kotlin + Jetpack Compose, osmdroid) do PT2VHF Repetidoras: consulta de repetidoras de radioamador do
Brasil por proximidade, com filtros. Textos, commits e documentação em português (BR). Repositório `alexpmr/repetidoras`. Mesmo padrão do
`alexpmr/PT2VHF-APRS-Android`.

- Base de dados: `data/repetidoras.xlsx` (formato Anatel) → `python3 scripts/planilha_para_json.py` →
  `app/src/main/assets/repetidoras.json`. Nunca editar o JSON à mão; corrigir a planilha ou o script.
- Frequências na planilha são do ponto de vista da estação: o radioamador escuta em `Freq. TX` e transmite em `Freq. RX`.
- Antes de subir: `./gradlew testDebugUnitTest assembleDebug` (também roda no GitHub Actions).
- Site do app: www.pt2vhf.com/repetidoras (repositório `alexpmr/PT2VHF-Site`).
