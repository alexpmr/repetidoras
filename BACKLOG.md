# Backlog

## Pendentes

### Não fica claro como incluir uma repetidora nova na base (15/12/2026)
- **Relato:** Celivaldo Dal Canalli, PP5CF (formulário do site, testador do Repetidoras). Perguntou como é o processo de inclusão de novas repetidoras. Já marcou como "fora do ar" 2 repetidoras próximas, mas informou que há 2 repetidoras nesses mesmos locais (aguardando ele confirmar se são repetidoras novas que substituíram as antigas e mandar os dados).
- **Causa provável:** o app e a página /repetidoras não explicam como sugerir a inclusão de uma repetidora que não está na base; a página só cita "inclusões ou ajustes aprovados" no ranking de colaboradores e o recurso "Em breve: está no ar?". Quem marca "fora do ar" não tem, no mesmo lugar, a opção de informar que outra repetidora entrou no local.
- **Resolvido na 0.9.0 (item 25):** botão "+" e "Há outra repetidora neste local?" no app; a página /repetidoras fica com a thread do site.
- **Resolver (ver item 25):** deixar visível no app um caminho para sugerir repetidora nova (ou explicar que é pelo formulário de contato), informando que a sugestão passa por aprovação; ao marcar "fora do ar", oferecer "há outra repetidora neste local"; descrever o processo na página /repetidoras. Avaliar a inclusão das 2 repetidoras quando o Celivaldo enviar os dados.

## Onde estamos
Versão 0.2.0 (primeira na Google Play, teste fechado): itens 1 (filtro por modo), 6, 7, 8 e 9 feitos; tom e
verificações das fontes D-STAR e LABRE-DF na base empacotada. Pendentes: 1 (DMR/C4FM sem fonte), 2 (precisa da API do
site), 3, 4 (segredos ANDROID_* no repositório) e 5.

## Próximos itens
1. [feito na 0.2.0 para FM e D-STAR] Filtro por modo (FM, DMR, D-STAR, C4FM/Fusion, Echolink…) e tom CTCSS/DCS: a planilha da Anatel não traz esses
   dados; precisa de uma fonte complementar.
2. [feito na 0.3.0] Indicar funcionamento da repetidora (funcionando / fora do ar / com problema), com envio para o site
   www.pt2vhf.com e contagem dos relatos recentes no app.
3. Página www.pt2vhf.com/repetidoras e aviso de nova versão (como no PT2VHF APRS).
4. [feito na 0.8.0: segredos criados pelo Alex em 15/12] APK release assinado pelo GitHub Actions (segredos `ANDROID_*`).
5. ~~Versão iOS.~~ Retirado do backlog a pedido do Alex (16/12).
6. [feito na 0.2.0] Mostrar em lista e em mapa onde a pessoa está e onde as repetidoras estão; permitir filtros e mostrar tudo por
   padrão (sem filtro ativo). Em boa parte já atendido na 0.1.0 (lista, mapa com a posição, filtros, tudo por padrão);
   conferir no aparelho.
7. [feito na 0.2.0] Tela de abertura (splash) conforme `docs/inspiracao/item7-splash.png`: torre com ondas, "PT2VHF Repetidoras",
   "Repetidoras do Radioamadorismo no Brasil", mapa do Brasil, Brasília ao pôr do sol, "Rede Brasileira de Repetidoras
   do Radioamadorismo" e "Powered by PT2VHF".
8. [feito na 0.2.0] Cadastro obrigatório do indicativo da pessoa no primeiro uso, enviado ao site www.pt2vhf.com para saber quem está
   usando o app, como nos outros apps PT2VHF.
9. [feito na 0.2.0] Na parte superior do app, mostrar a quantidade de repetidoras cadastradas. A 0.1.0 já mostra "X de Y repetidoras"
   abaixo do título; conferir se atende ou se deve ficar mais destacado.
10. [feito na 0.4.0] "Abrir no mapa" no detalhe abre o navegador padrão do celular em vez de um app de mapas com a repetidora
    marcada. Abrir o app de mapas (ou o mapa do próprio app) já com a repetidora plotada. (Alex, 15/12)
11. [feito na 0.4.0] Ao fechar o app (voltar na tela principal), ele continua em segundo plano. Pedir confirmação ("Deseja fechar o
    app?") e, confirmando, encerrar de fato. (Alex, 15/12)
12. [feito na 0.4.0] Quando uma repetidora for sinalizada como fora do ar, mostrá-la esmaecida (lista e mapa) com uma indicação
    negativa. (Alex, 15/12)
13. [feito na 0.4.0] Toda repetidora aferida mostra um sinal: verde de positivo (no ar) ou vermelho de negativo (fora do ar). Incluir
    um filtro com as opções "todas", "no ar" e "desligadas"; padrão "todas". (Alex, 15/12)
14. [feito na 0.4.0] Filtro de modo: FM e D-STAR são coisas distintas, mas hoje o filtro permite escolher ambas ao mesmo tempo.
    Separar os modos (escolha de um modo por vez) e incluir também DMR e C4FM. Os modos ficam abaixo das bandas
    no painel de filtros. (Alex, 15/12)
15. [feito na 0.4.0] Direção do aparelho (bússola do detalhe e setas da lista): usar primariamente o rumo do GPS (bearing do
    deslocamento); usar o magnetômetro só quando estiver parado. (Alex, 15/12)
16. [feito na 0.7.0] Aceitar só indicativos reais de radioamador no cadastro (hoje vale qualquer texto no formato de indicativo),
    para não aceitar qualquer coisa. Ex.: conferir numa lista de indicativos válidos. (Alex, 15/12)
17. [feito na 0.7.0] Na tela de entrada, junto do campo do indicativo, uma opção "Não sou radioamador": a pessoa usa o app (consulta,
    lista, mapa), mas sem poder aferir nem sugerir correções, que ficam exclusivas dos radioamadores. A resolver: desde
    a 0.5.0 o download da base exige login com indicativo e e-mail, então o site precisa de outra forma de identificar
    quem não é radioamador (ex.: só e-mail confirmado, com os mesmos limites). (Alex, 15/12)
18. [feito na 0.8.0] Marcar as repetidoras com licença vencida na Anatel (dados da tabela anatel_radioamador do site, atualizada toda
    segunda-feira). (Alex, 15/12)
19. [feito na 0.8.0] Avisar, a cada semana, quando a Anatel licenciar uma repetidora nova (mesma fonte da tabela anatel_radioamador).
    (Alex, 15/12)
20. [feito na 0.8.0] Selo de confiança em cada repetidora (lista e detalhe), calculado com o que o banco já tem:
    - Verde, "confirmada": a maioria das aferições recentes diz no ar (ex.: "No ar, confirmada por 3 colegas, a última
      há 5 dias").
    - Amarelo, "sem confirmação recente": nenhuma aferição na janela, ou dados só das fontes (Anatel, LABRE, dstar);
      mostra o último estado conhecido.
    - Vermelho, "provavelmente fora": a maioria recente diz fora do ar, ou licença vencida na Anatel (item 18).
    - Cinza, "nunca aferida": sem nenhuma aferição.
    Regra: contam só as aferições dos últimos 30 dias, uma por indicativo (a mais recente de cada um); vale a maioria
    nessa janela; empate decide a aferição mais recente. No detalhe, mostrar a contagem quando houver divergência
    (ex.: "2 no ar, 1 fora"). Filtro "só confirmadas" na lista. Prazo de 30 dias ajustável. (Alex, 15/12)
21. [feito na 0.8.0] Consulta de radioamadores (callbook), com os dados da tabela anatel_radioamador do site:
    - Consulta só por indicativo exato (ex.: PT2ABC) mostra nome, cidade, UF, classe e situação da licença. Sem busca
      por nome e sem listagem, para não dar para copiar a base.
    - Só para quem está logado como radioamador (não visitante), com limite de consultas por conta.
    - Nunca mostrar CPF nem Fistel, nem mascarados.
    - Sem pedido de retirada: os dados já são públicos no site da Anatel. A ficha mostra "Fonte: Anatel" (exceção
      pedida pelo Alex à regra de não citar a Anatel no app). (Alex, 15/12)
    - Tocar no indicativo de quem aferiu uma repetidora (histórico) ou no ranking abre a ficha. (Alex, 15/12)
22. [feito na 0.9.0] Ao abrir, checar se há versão nova; se houver, mostrar que existe nova versão com um botão que abre a página do
    app na Play Store. Desde a 0.7.0 o app já pergunta pela atualização da Play (In-App Updates), mas isso depende
    da Play reconhecer a instalação e não oferece o botão para a loja; conferir por que não apareceu e, se preciso,
    usar também a versão publicada pelo site (update.php) como fonte. (Alex, 15/12)
23. [feito na 0.9.0] Mostrar a versão do app (ex.: "versão 0.8.0") na tela de abertura (splash). (Alex, 15/12)
24. [feito na 0.9.0] Filtro "Situação" com as opções Todas, Não verificadas, No ar e Desligada (hoje: todas, só confirmadas,
    provavelmente fora). Mapeamento sugerido pelo selo do item 20: Não verificadas = nunca aferida ou sem confirmação
    recente; No ar = confirmada; Desligada = provavelmente fora. (Alex, 15/12)
25. [feito na 0.9.0] Incluir repetidora nova pelo app (incluir.php do site): indicativo, frequência de escuta e shift (ou transmissão),
    tom CTCSS, modo, cidade/UF, satélite, potência, altura e observação, e a posição por coordenadas, grid locator
    (ex.: GH64be) ou "usar minha posição". Entra como pendente e aparece para todos quando aprovada (2 confirmações ou
    moderador). Resolve também o relato do Celivaldo (seção "Não fica claro como incluir uma repetidora nova", acima):
    botão visível "Incluir repetidora" e, ao marcar "fora do ar", a opção "há outra repetidora neste local".
    Regra de negócio: quem incluiu a repetidora não afere nem confirma essa mesma repetidora, para haver contraprova
    (o app esconde os botões para ele; a API do site também recusa). (Alex, 16/12)
26. [feito na 0.10.0] Campo "Endereço" no detalhe da repetidora, obtido das coordenadas pelo OpenStreetMap (geocodificação reversa),
    para dar uma noção mais precisa de onde ela está. Não substitui cidade e UF. O endereço é gerado e guardado na
    base do site (thread do banco) e chega ao app pela sincronização; o app só mostra. (Alex, 16/12)
27. [feito na 0.10.0] A parte superior da tela está "partindo" (barra do topo quebrando ou cortando no celular do Alex, POCO
    22101320G), depois que entraram os ícones "+" (incluir) e de consulta ao lado do indicativo e do título com a
    contagem. Reorganizar o topo para caber em telas estreitas. (Alex, 16/12)
    - Print do Alex (0.9.0): o título "PT2VHF Repetidoras" quebra em duas linhas e a linha "1.505 repetidoras
      cadastradas" fica cortada atrás do campo de busca. À direita ficam "+", o ícone de pessoa (consulta, item 28)
      e o indicativo "PT2VHF". Na mesma tela, a linha de filtros (Situação, Todos os estados, Qu...) também corta à
      direita.
28. [feito na 0.10.0] A consulta de radioamadores está discreta como ícone: trocar por um botão com o texto "Consulta radioamadores".
    (Alex, 16/12)
29. [feito na 0.11.0] Ponteiro de direção das repetidoras invertido 180°: no primeiro teste andando na rua, todas as setas (lista e
    bússola do detalhe) apontavam para o lado oposto. A conta do rumo (Geo.rumoGraus) e o anguloSeta conferem no
    papel; investigar no aparelho a origem do rumo do aparelho em movimento (rumo do GPS do item 15) e o giro da
    tela, e cobrir com teste. (Alex, 16/12, por voz)
30. [feito na 0.11.0] Redesenhar a agulha: o ponteiro atual é simples demais. Usar o visual de uma bússola antiga, com agulha clássica
    (losango, ponta destacada) e rosa dos ventos no estilo. (Alex, 16/12, por voz)
31. [feito na 0.11.1] Mostrar a distância até a repetidora na tela da bússola (detalhe), não só na lista. (Alex, 16/12)
Obs. (Alex, 16/12): primeiro pediu para não alterar a versão na Play até a produção ser aprovada; depois pediu a
0.11.0 com os itens 29 e 30 por causa da direção invertida.
32. [feito na 0.12.0] De 1 a 5 estrelas amarelas em cada repetidora (lista e detalhe), para ver a confiança de relance. (Alex, 17/12)
    Cálculo aprovado pelo Alex (17/12), a partir do selo do item 20: 1 = provavelmente fora ou licença
    vencida; 2 = nunca aferida; 3 = sem confirmação recente; 4 = confirmada por 1 colega; 5 = confirmada por 2 ou
    mais colegas nos últimos 30 dias, sem divergência.
    - Considerar também a situação da licença na Anatel (licenca_validade): em dia soma; vencida tira estrelas
      conforme o atraso (ex.: vencida há até 30 dias perde 1, há mais de 1 ano fica com 1 estrela). (Alex, 17/12)
33. [feito na 0.12.0] Na inclusão (item 25) e na sugestão de correção de frequência, ao informar a escuta, já sugerir o shift padrão da
    banda (ex.: 2 m −0,6 MHz, 70 cm +5 MHz, conforme o segmento) e preencher a transmissão. Se o usuário escolher ou
    digitar um shift diferente do padrão, mostrar um alerta de que pode estar errado (sem bloquear o envio).
    (Alex, 17/12)

### Sugestões do PP5PK na inclusão de repetidora (17/12/2026)
34. [feito na 0.13.0] Shift na inclusão: o "5" dos botões de shift parece alterar em kHz, não em MHz (relato do PP5PK). A intenção é
    ±5 MHz (70 cm). Conferir no aparelho se a transmissão calculada sai errada; de todo jeito, rotular os botões com
    a unidade ("−600 kHz", "+600 kHz", "−5 MHz", "+5 MHz", "Simplex") e mostrar o shift resultante ao lado da
    transmissão. (Alex, 17/12)
35. [feito na 0.13.0] Inclusão de repetidora D-STAR: pedir também RPT1 e RPT2, necessários para configurar o rádio. RPT1 é o indicativo
    com o módulo no 8º caractere (normalmente B, ex.: "PT2AAA B"); RPT2 é o indicativo com G no 8º caractere (gateway,
    ex.: "PT2AAA G"). Preencher automaticamente a partir do indicativo (módulo B e G), permitir alterar o módulo
    (A, B, C) e mostrar RPT1/RPT2 no detalhe das repetidoras D-STAR. Precisa de campo novo na base do site.
    (Alex, 17/12)
36. [feito na 0.13.0] Contato do responsável pela repetidora: campo de e-mail ou telefone, mais uma observação livre do responsável
    (ex.: horário, clube, como reportar problema). Pedir na inclusão e permitir sugerir por correção; mostrar no
    detalhe com toque para ligar ou mandar e-mail. Precisa de campos novos na base do site. Por ser dado pessoal,
    mostrar só para quem entrou no app (não no site público) e só o que o responsável ou quem incluiu informou.
    (Alex, 17/12)
37. [feito na 0.13.0] Tipo da estação na inclusão: "Repetidora" (padrão) ou "Hotspot" (ponto de acesso de pequeno alcance, ex.: MMDVM
    pessoal, não uma repetidora propriamente dita). Mostrar um selo "Hotspot" na lista e no detalhe e um filtro para
    mostrar ou esconder hotspots. Precisa de campo novo na base do site. (Alex, 17/12)
    - O tipo é independente do modo: um hotspot pode ser D-STAR, DMR, C4FM etc. (e FM), com os mesmos campos de modo
      e o filtro de modo valendo para ele. (Alex, 17/12)
38. [feito na 0.13.0] D-STAR na lista de repetidoras: mostrar o módulo (sufixo do RPT1: A, B, C, D…) de cada repetidora D-STAR, por
    exemplo um selo "D-STAR B", já que o RPT2 é sempre G mas o módulo muda. Depende do RPT1 do item 35. (PP5PK, via
    Alex, 17/12)
39. [feito na 0.14.0] Tom (subtom CTCSS) na inclusão e na sugestão de correção: em vez de campo livre, uma lista com todos os tons CTCSS
    padrão (67,0 a 254,1 Hz), sendo a primeira opção em branco (sem subtom). (Alex, 17/12)
40. [feito na 0.14.0] Ao incluir (ou corrigir) uma frequência, respeitar a regra de frequências de repetidoras (subfaixas de entrada e
    saída do Ato Anatel 926/2024, as mesmas que o site já valida; ver faixas-repetidoras-anatel.md na memória do
    projeto): só aceitar shift + ou − compatível com a subfaixa, ou simplex. Simplex só como hotspot, com o modo
    digital obrigatório (D-STAR, DMR ou C4FM). Mostrar o motivo quando recusar. (Alex, 17/12)
41. [feito na 0.14.0] Estrelas (item 32): mostrar só as estrelas cheias, sem as vazias (3 estrelas = "★★★", não "★★★☆☆"). (Alex, 17/12)
42. [feito na 0.14.0] Bússola do detalhe igual à do app Sonde Finder (do Alex): mesma agulha e mesmo desenho do mostrador, com a
    distância. Pegar o modelo no repositório do Sonde Finder. (Alex, 17/12)
43. [feito na 0.14.0] Filtro de hotspot (item 37): trocar o botão "Sem hotspots" por "Hotspot", ao lado do C4FM na linha dos modos;
    ligado, mostra só os hotspots. Em cada repetidora que for hotspot, o selo "Hotspot" aparece junto dos selos de
    modo (D-STAR, DMR…), no mesmo estilo. (Alex, 17/12)
44. [feito na 0.14.0] Filtro "Situação" (item 24) com novos nomes: "Confirmada no ar", "Confirmada desligada", "Não verificada" e
    "Todas", com tudo ligado por padrão (leitura: as três situações viram opções marcáveis, todas marcadas de início,
    e "Todas" marca ou desmarca as três). Mesmos nomes no site. (Alex, 17/12)
45. [feito na 0.14.0] Modo APRS, como D-STAR, DMR e C4FM: filtro, selo, inclusão e correção. Digipeater APRS é
    simplex e passa na regra do item 40. A base será populada depois com digipeaters. (Alex, 17/12)
46. [feito na 0.15.0] Frequências sempre completas, com 3 casas decimais (147,180, não 147,18). Shift com as opções que a banda permite
    pelas subfaixas da Anatel (2 m: −600 kHz, simplex, +600 kHz; 70 cm: −5 MHz…), com alarme quando o shift não bate
    com a regulamentação, e o shift mostrado entre as duas frequências. Igual ao que o site está fazendo. (Alex, 17/12)
47. [feito na 0.15.0] Campo "Responsável" (indicativo do radioamador responsável, opcional), antes do Contato (e-mail ou telefone), na
    inclusão, na correção e no detalhe. Nome do campo na API a combinar com o site (proposta: "responsavel"). (Alex, 17/12)
48. [feito na 0.15.0] Splash: o texto "versão 0.14.0" fica por cima de "Powered by PT2VHF" no rodapé; afastar os dois. (Alex, 17/12)
49. [feito na 0.15.0] Detalhe mais compacto, para a bússola caber na tela com a distância. A frequência fica como está, e o shift vai à
    direita dela, na mesma fonte e cor (ex.: "146.950 MHz −600"); não precisa da linha com a banda. Abaixo, numa
    linha: "Tom: 88.5 · Modo FM · Banda 2 m". O endereço do OSM sai do topo e vai para baixo da distância, na
    bússola, e abaixo do endereço fica a cidade onde a repetidora foi registrada. (Alex, 17/12, com print do
    detalhe da PT2VHF)
50. [feito na 0.16.0] Salvar a configuração dos filtros (texto, bandas, modo, Hotspot, situações, UF, raio, favoritas, novas,
    satélite) e restaurar ao fechar e abrir o app de novo. (Alex, 18/12)
51. [feito na 0.16.0] Filtros em menus marcáveis, como o de Situação (item 44): "Banda" e "Modo" (FM, D-STAR, DMR, C4FM, APRS) viram
    menus em que se marcam todas ou só algumas opções, todas marcadas por padrão. Ordem dos filtros: Situação,
    Banda, Modo, UF, Distância e Favoritos. Todas as escolhas ficam memorizadas (item 50). Um filtro que não está
    com tudo marcado muda de cor, para indicar que está filtrando. (Alex, 18/12)
52. [feito na 0.16.0] Detalhe: o shift ao lado da escuta com fonte menor (um valor grande como "+600 kHz" passa da largura); sem tom,
    mostrar "Tom: Não" em vez de "sem tom"; tirar o texto abaixo da bússola ("Siga a agulha laranja…"). (Alex, 18/12)
53. [feito na 0.17.0] Filtros: quando não estão com tudo marcado, só o botão fica destacado, sem mostrar as opções
    marcadas (estava poluído). Tirar o botão "Via satélite". Novo filtro "Tipo" com Todos, Repetidoras e Hotspot.
    (Alex, 18/12)
54. [feito na 0.17.0] Tela de abertura por 5 segundos antes de abrir o app. (Alex, 18/12)
55. [feito na 0.18.0] Responsável com o nome completo do titular na Anatel (sem CPF nem CNPJ) e campo Fistel,
    populados pelo site a partir da Anatel; no app, Responsável aceita nome ou indicativo e o Fistel aparece no
    detalhe. (Alex, 18/12)
56. [cancelado em 22/12: Alex prefere todos os modos habilitados por padrão, APRS incluído] Modo APRS desmarcado por padrão no filtro de Modo, para não poluir a lista e o mapa (a base vai receber as
    estações e os digipeaters APRS de um KML). Quem quiser ver, marca APRS no filtro. Filtros já salvos (item 50)
    também passam a vir sem APRS na primeira abertura da versão nova. (Alex, 22/12)
57. [feito na 0.19.0] Atualização do app a cada abertura: hoje ele já consulta a Play ao abrir ou voltar e mostra um aviso para tocar.
    Passar a iniciar a atualização imediata direto ao abrir, sem depender do toque no aviso, sempre que a Play
    tiver versão nova (e manter a checagem em toda abertura, inclusive a fria). Quem instalou fora da Play segue
    com o aviso do site. (Alex, 22/12)
58. [feito na 0.19.0] Lista principal: mostrar sempre o selo do modo em cada repetidora, inclusive FM (hoje o FM e as sem modo
    informado ficam sem selo; aparecem só D-STAR, DMR, C4FM e APRS). Sem modo informado, mostrar "FM", como o
    filtro já considera. (Alex, 22/12)
59. Upload do AAB para o Google Play automático, pela API Google Play Developer (Publishing API) com uma conta de
    serviço, para não depender de arrastar o arquivo no navegador: o CI (ou o Claude) sobe o AAB assinado na faixa
    de teste fechado e preenche as notas; o envio à revisão continua só com o ok do Alex. Precisa criar a conta de
    serviço no Google Cloud, dar acesso a ela na Play Console e guardar a chave JSON como segredo do GitHub
    (nunca no repositório). (Alex, 22/12)
60. [feito na 0.20.0] Lista: ao rolar, abrir uma repetidora e voltar, a lista deve continuar no ponto em que estava, e não voltar para
    o início (guardar a posição de rolagem da lista ao abrir o detalhe). (Alex, 23/12)
61. [feito na 0.21.0] Em todas as versões, mostrar ao lado do número a data em que a versão foi gerada,
    entre parênteses e em fonte menor. (Alex, 25/12)
62. [feito na 0.22.0] Sempre que houver carga de alguma fonte, mostrar um aviso depois da abertura, que fecha no OK e aparece uma
    vez só para cada carga. (Alex, 27/12)
63. Boas-vindas aos novos radioamadores: depois da tela de abertura, mostrar "Bem-vindo aos novos radioamadores do mês!"
    e, abaixo, a relação de quem iniciou no mês corrente (indicativos novos na Anatel). A lista acumula a cada nova
    rodada de atualização e recomeça na virada do mês. O app busca a lista em um arquivo no site, gerado a cada rodada.
    (Alex, 29/12)
    - A definir: quando a tela aparece (sugestão: uma vez a cada rodada com novatos, fechando no OK, como o aviso do
      item 62); se a relação traz só o indicativo ou também nome e cidade/UF; e como separar quem é mesmo novato de
      quem só trocou de indicativo.
    - Depende do site: guardar a data em que cada indicativo apareceu na base da Anatel e publicar o arquivo do mês.
