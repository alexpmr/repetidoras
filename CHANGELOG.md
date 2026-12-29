# Changelog

## 0.23.0 <sub>(29/12/2026)</sub> (versionCode 27)
- Depois da abertura, "Bem-vindo aos novos radioamadores do mês!" mostra os indicativos novos na Anatel no mês
  corrente. A lista cresce a cada rodada de atualização, recomeça na virada do mês e fecha no OK (uma vez por rodada).
## 0.22.0 <sub>(27/12/2026)</sub> (versionCode 26)
- Depois da abertura, um aviso mostra as fontes (Anatel, dstar.com.br, LABRE-DF...) que trouxeram novidades para a
  base, com a data e a quantidade de repetidoras. Fecha no OK e cada atualização aparece uma vez só.
## 0.21.0 <sub>(25/12/2026)</sub> (versionCode 25)
- A data em que a versão foi gerada aparece entre parênteses, em fonte menor, ao lado do número: na abertura e no
  aviso de nova versão.
## 0.20.0 <sub>(22/12/2026)</sub> (versionCode 24)
- Lista guarda a posição da rolagem: ao abrir uma repetidora (ou ir ao mapa) e voltar, continua no mesmo ponto.
## 0.19.0 <sub>(22/12/2026)</sub> (versionCode 23)
- Ao abrir o app, se a Play tiver versão nova, a atualização já começa sozinha (sem precisar tocar no aviso). Se
  for cancelada, o aviso continua e ela é oferecida de novo na próxima abertura.
- Lista mostra o selo do modo em todas as repetidoras, inclusive FM (sem modo informado aparece como FM).
## 0.18.1 <sub>(17/12/2026)</sub> (versionCode 22)
- Ao atualizar, o app baixa a base completa uma vez, para trazer o responsável e o Fistel também nas repetidoras
  que já tinham sido sincronizadas por uma versão anterior.
## 0.18.0 <sub>(17/12/2026)</sub> (versionCode 21)
- Responsável passa a aceitar o nome completo (como o titular na Anatel) ou um indicativo, até 200 caracteres. No
  detalhe, indicativo abre a consulta do radioamador; nome aparece como texto.
- Número Fistel da estação no detalhe, junto do responsável (vem da Anatel pelo site).
## 0.17.0 <sub>(17/12/2026)</sub> (versionCode 20)
- Filtros mais limpos: cada menu mostra só o nome (Situação, Banda, Modo, Tipo, UF, Distância) e fica amarelo
  quando está filtrando, sem listar as opções marcadas.
- Novo filtro "Tipo": Todos, Repetidoras ou Hotspot (no lugar do botão Hotspot).
- Sai o botão "Via satélite".
- A tela de abertura fica 5 segundos antes de abrir o app.
## 0.16.0 <sub>(17/12/2026)</sub> (versionCode 19)
- Filtros em menus, na ordem Situação, Banda, Modo, UF, Distância e Favoritas. Banda e Modo agora deixam marcar
  todas ou só algumas opções (todas marcadas de início), como a Situação. Um filtro que está filtrando fica amarelo.
- Os filtros ficam guardados: ao fechar e abrir o app, voltam como estavam (o texto da busca não é guardado).
- Detalhe: shift em fonte menor ao lado da escuta, "Tom: Não" quando não há tom, e sem o texto de instrução abaixo
  da bússola.
## 0.15.0 <sub>(17/12/2026)</sub> (versionCode 18)
- Frequências sempre completas, com 3 casas (147.180). Na inclusão, o campo se completa ao sair dele.
- Shift da inclusão só com as opções que a banda permite pela Anatel (2 m: −600 kHz e +600 kHz; 70 cm: −5 MHz…),
  e simplex só quando vale (hotspot digital ou APRS). Shift fora da regra mostra o alarme da regulamentação.
- Campo "Responsável" (indicativo do radioamador responsável, opcional) antes do contato: na inclusão, na sugestão
  de correção e no detalhe (toque abre a consulta do radioamador).
- Detalhe mais compacto: o shift fica à direita da escuta, na mesma fonte e cor; abaixo, "Tom · Modo · Banda". O
  endereço do OSM e a cidade passam para baixo da distância, na bússola.
- Abertura: a versão vai para o canto de cima e não fica mais sobre "Powered by PT2VHF".
## 0.14.0 <sub>(17/12/2026)</sub> (versionCode 17)
- Tom CTCSS escolhido numa lista com os tons padrão (67,0 a 254,1 Hz), com "Sem tom" primeiro, na inclusão e na
  sugestão de correção.
- Frequências seguem as subfaixas de repetidoras da Anatel (Ato 926/2024): a escuta precisa estar numa saída e a
  transmissão na entrada correspondente, com o motivo mostrado quando não confere. Simplex só para hotspot de modo
  digital (D-STAR, DMR, C4FM, APRS) ou digipeater APRS. Shift sugerido pelas mesmas subfaixas (6 m −500 kHz,
  33 cm −25 MHz).
- Estrelas mostram só as cheias.
- Bússola no modelo do PT2VHF Sonde Finder: mostrador escuro com graduação, N vermelho, agulha laranja de ADF e
  movimento suave; distância grande abaixo dela. A seta da lista usa a mesma agulha.
- Filtro "Hotspot" ao lado dos modos (mostra só hotspots), no lugar de "Sem hotspots"; selo "Hotspot" junto dos
  selos de modo.
- Filtro de situação com opções marcáveis: "Confirmada no ar", "Confirmada desligada" e "Não verificada", todas
  marcadas por padrão, e "Todas" marca ou desmarca as três.
- Modo APRS (filtro, selo, inclusão e correção), para os digipeaters.
## 0.13.0 <sub>(16/12/2026)</sub> (versionCode 16)
- Botões de shift da inclusão com a unidade ("−600 kHz", "−5 MHz"…) e o shift resultante mostrado abaixo da
  transmissão (sugestão do PP5PK).
- D-STAR: RPT1 e RPT2 na inclusão (preenchidos pelo indicativo, módulo B ou outro, e G) e no detalhe, para programar
  o rádio. Também dá para sugerir correção deles.
- Contato do responsável (e-mail ou telefone) e observação dele: na inclusão, por sugestão de correção e no detalhe,
  com toque para ligar ou mandar e-mail.
- Lista mostra o módulo das repetidoras D-STAR (ex.: "D-STAR B").
- Tipo "Hotspot" (pequeno alcance, qualquer modo) na inclusão, com selo na lista e no detalhe e filtro "Sem hotspots".
## 0.12.0 <sub>(16/12/2026)</sub> (versionCode 15)
- Estrelas de 1 a 5 em cada repetidora (lista e detalhe): 5 = confirmada por 2 ou mais colegas sem divergência,
  4 = confirmada, 3 = sem confirmação recente, 2 = nunca aferida, 1 = provavelmente fora. Licença vencida tira
  estrelas conforme o atraso (até 30 dias: −1; até 1 ano: −2; mais de 1 ano: fica com 1).
- Favoritas passam a ter um coração (♥), para não confundir com as estrelas.
- Incluir repetidora: ao digitar a escuta, o app já sugere o shift comum da faixa e preenche a transmissão. Shift
  diferente do comum mostra um aviso (sem impedir o envio). O mesmo aviso aparece ao sugerir correção de frequência.
## 0.11.1 <sub>(16/12/2026)</sub> (versionCode 14)
- Distância até a repetidora em destaque acima da bússola, no detalhe.
## 0.11.0 <sub>(16/12/2026)</sub> (versionCode 13)
- Corrige a direção invertida (180°) das setas e da bússola com o celular em pé ou num suporte de carro: o rumo do
  sensor agora usa para onde o usuário olha (topo da tela somado ao verso do aparelho), não só o topo da tela.
- Rumo do GPS em movimento não é mais descartado quando o relógio do celular está atrás da hora do GPS.
- Bússola com visual de bússola antiga: aro de latão, mostrador de pergaminho, rosa dos ventos de 16 pontas e agulha
  clássica (carmim na ponta, azul-aço na cauda), também nas setas da lista.
## 0.10.0 <sub>(16/12/2026)</sub> (versionCode 12)
- Endereço aproximado da repetidora no detalhe, pelas coordenadas (© OpenStreetMap), sem substituir cidade e UF.
  Chega pela sincronização assim que o site gerar.
- Topo reorganizado: o título não quebra mais e a contagem de repetidoras aparece inteira.
- Botões "Consulta radioamadores" e "Incluir repetidora" com texto, logo abaixo da contagem.
## 0.9.0 <sub>(15/12/2026)</sub> (versionCode 11)
- Incluir repetidora nova pelo app (botão "+" no topo, ou "Há outra repetidora neste local?" no detalhe): indicativo,
  escuta e shift (ou transmissão), modo, tom, cidade/UF, posição por coordenadas, grid locator ou "usar a minha
  posição", satélite, potência, altura e observação. Fica pendente até outros 2 colegas confirmarem; as inclusões
  pendentes aparecem num cartão acima da lista, com "Confirmo" e "Não confere".
- Quem incluiu a repetidora não afere nem confirma a própria inclusão (contraprova).
- Filtro "Situação": Todas, Não verificadas, No ar e Desligada.
- Ao abrir, o app confere no site se há versão nova aprovada na Google Play e mostra o botão "Ir para a Play Store".
- A tela de abertura mostra a versão do app.
## 0.8.0 <sub>(15/12/2026)</sub> (versionCode 10)
- Selo de confiança em cada repetidora: confirmada (verde), sem confirmação recente (amarelo), provavelmente fora
  (vermelho) e nunca aferida. Vale a maioria das aferições dos últimos 30 dias, um voto por indicativo; empate decide a
  mais recente. O detalhe mostra a contagem quando há divergência. Filtro "Situação: só confirmadas".
- Licença vencida conta como provavelmente fora.
- Repetidoras licenciadas nos últimos 7 dias ganham o selo "Nova", com aviso e filtro "Novas".
- Consulta de radioamadores pelo indicativo (ícone no topo ou tocando no indicativo do histórico): nome, cidade, classe e
  licença, com "Fonte: Anatel". Só para radioamadores.
- GitHub Actions confere a chave quando assina o AAB (item 4).
## 0.7.0 <sub>(15/12/2026)</sub> (versionCode 9)
- "Não sou radioamador" na entrada: usa o app com login só por e-mail; aferir e sugerir correções ficam para os
  radioamadores.
- O site só aceita indicativos reais de radioamador; indicativo recusado mostra o motivo e deixa trocar.
- Aviso de nova versão: quando uma versão nova for aprovada na Google Play, o app oferece atualizar.
## 0.6.0 <sub>(14/12/2026)</sub> (versionCode 8)
- Ao aferir, dá para deixar uma observação. Novo "Sugerir correção" (frequência de escuta/transmissão, tom, modo,
  observação), que vale quando outros 2 colegas confirmarem.
- "Observações e histórico" no detalhe: o changelog da repetidora com o indicativo de quem fez cada coisa, e botões
  para confirmar ou recusar as sugestões pendentes.

## 0.5.0 <sub>(14/12/2026)</sub> (versionCode 7)
- A base não vem mais dentro do app: no primeiro uso, depois do indicativo, o app pede o login (código por e-mail),
  baixa as repetidoras do Brasil todo e guarda no aparelho. Depois busca só o que mudou; sem internet usa a cópia salva.
- Trocar o indicativo pede novo login.
- Com o app aberto, sincroniza com o site a cada 5 minutos: aferições feitas por outros chegam sem reabrir o app.
## 0.4.0 <sub>(14/12/2026)</sub> (versionCode 6)
- "Ver no mapa" no detalhe abre o mapa do próprio app, centrado na repetidora, em vez do navegador.
- Voltar na tela principal pergunta "Fechar o app?" e, confirmando, fecha de fato (sai também dos recentes).
- Repetidoras aferidas mostram um sinal verde (✔ no ar) ou vermelho (✖ fora do ar), na lista, no detalhe e no mapa.
- Fora do ar fica esmaecida na lista e no mapa (marcador vermelho).
- Novo filtro de situação: todas (padrão), no ar ou desligadas.
- Filtro de modo abaixo das bandas, um modo por vez: FM, D-STAR, DMR e C4FM. Sem modo informado conta como FM.
- Direção (bússola e setas): em movimento usa o rumo do GPS; parado, o magnetômetro.
## 0.3.0 <sub>(14/12/2026)</sub> (versionCode 5)
- Sincronização com o site www.pt2vhf.com: o app baixa só o que mudou e apaga as removidas; sem internet usa a
  cópia local.
- Indicar funcionamento ("Está no ar" / "Fora do ar") na tela de detalhe, com login pelo indicativo e código por e-mail.
- Favoritas: estrela no detalhe, filtro "★ Favoritas", favoritas no topo da lista e em amarelo no mapa.
- Bússola na tela de detalhe, com a seta apontando para a repetidora.
- Seta de direção em cada repetidora da lista (relativa ao aparelho quando há bússola).
- Nome do app no telefone: "Repetidoras".
- Base com 1.290 repetidoras.

## 0.2.2 <sub>(14/12/2026)</sub> (versionCode 4)
- Cadastro do indicativo: o teclado não esconde mais o campo nem o botão, e o texto da tela ficou legível.
- O app mostra só o indicativo (ex.: PT2DIG), sem o código interno (-000, -DSTAR, -LABREDF).
- Tiradas as menções à Anatel do app.
- Base com 1.301 repetidoras: duplicatas juntadas e frequências corrigidas.

## 0.2.1 <sub>(14/12/2026)</sub> (versionCode 3), primeira versão no teste fechado da Google Play
- Alvo Android 16 (targetSdk 36), exigido pela Google Play. A 0.2.0 foi recusada por usar o 35.

## 0.2.0 <sub>(14/12/2026)</sub> (versionCode 2), primeira versão no teste fechado da Google Play
- Tela de abertura com a arte do PT2VHF Repetidoras.
- Cadastro obrigatório do indicativo no primeiro uso; só o indicativo é enviado ao site www.pt2vhf.com
  (`update.php?product=repetidoras&call=`). Dá para trocar tocando no indicativo no topo.
- Quantidade de repetidoras cadastradas em destaque no topo, com o total do filtro quando há filtro.
- Filtro por modo (FM, D-STAR) e selos de modo e de "Verificada" na lista.
- Detalhe com tom (CTCSS), modo, data e autor da última verificação no ar e observações.
- Base com 1.310 repetidoras: Anatel + CHIRP + dstar.com.br + LABRE-DF.

## 0.1.0
- Primeira versão: lista por distância, filtros por banda/estado/raio/satélite, detalhe e mapa.
