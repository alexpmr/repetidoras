package com.pt2vhf.repetidoras.ui

import androidx.activity.compose.BackHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.AssistChip
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.pt2vhf.repetidoras.core.CargaFonte
import com.pt2vhf.repetidoras.core.Confiabilidade
import com.pt2vhf.repetidoras.core.Filtro
import com.pt2vhf.repetidoras.core.Fontes
import com.pt2vhf.repetidoras.core.Novatos
import com.pt2vhf.repetidoras.core.Posicao
import com.pt2vhf.repetidoras.core.Repetidora
import com.pt2vhf.repetidoras.core.filtrar
import com.pt2vhf.repetidoras.data.Api
import com.pt2vhf.repetidoras.data.Base
import com.pt2vhf.repetidoras.data.ErroApi
import com.pt2vhf.repetidoras.data.Registro
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRepetidoras(
    posicao: Posicao?,
    rumoGps: Float?,
    /** Versão nova disponível na Play ("" quando só a Play sabe o número); null = nenhuma. */
    novaVersao: String?,
    onAtualizar: () -> Unit,
    onAdiarAtualizacao: () -> Unit,
    temPermissao: Boolean,
    onPedirLocalizacao: () -> Unit,
    indicativo: String?,
    onIndicativo: (String) -> Unit,
    onFechar: () -> Unit,
) {
    val contexto = LocalContext.current
    val armazem = remember { Base(contexto) }
    val registro = remember { Registro(contexto) }
    var base by remember { mutableStateOf<List<Repetidora>?>(null) }
    var carregada by remember { mutableStateOf(false) } // já leu a cópia salva (pode não existir)
    var token by remember { mutableStateOf(registro.token) }
    var visitante by remember { mutableStateOf(registro.visitante) }
    var erroBase by remember { mutableStateOf<String?>(null) }
    var tentativa by remember { mutableIntStateOf(0) }
    var favoritas by remember { mutableStateOf(registro.favoritas) }
    var sincronizando by remember { mutableStateOf(false) }

    // Cópia salva na hora (funciona sem internet).
    LaunchedEffect(Unit) {
        base = withContext(Dispatchers.IO) { armazem.carregar() }
        carregada = true
    }
    // Com login: sem cópia baixa o Brasil todo; com cópia só o que mudou. Erros não atrapalham quem já tem a base.
    // Depois repete a cada 5 min (limite do site) com o app na tela, para as aferições dos outros chegarem logo.
    val ciclo = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(carregada, token, tentativa) {
        if (!carregada) return@LaunchedEffect
        var primeira = true
        while (true) {
            val t = token ?: return@LaunchedEffect
            if (primeira || ciclo.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                if (primeira) sincronizando = true
                erroBase = null
                try {
                    val nova = withContext(Dispatchers.IO) { armazem.sincronizar(base, t) }
                    if (nova != null) base = nova
                } catch (e: ErroApi) {
                    when (e.codigo) {
                        "token" -> { registro.token = null; token = null; return@LaunchedEffect }
                        "limite" -> if (base == null) erroBase = "Limite de downloads da base atingido para hoje. Tente de novo amanhã."
                        else -> if (base == null) erroBase = e.message
                    }
                } catch (_: Exception) {
                    if (base == null) erroBase = "Sem conexão com o site. Conecte-se à internet para baixar as repetidoras."
                } finally {
                    sincronizando = false
                }
                if (base == null) return@LaunchedEffect // sem base: espera o "Tentar de novo"
                primeira = false
            }
            delay(5 * 60_000L + 10_000L)
        }
    }
    var aba by rememberSaveable { mutableIntStateOf(0) }
    // Item 50: o filtro volta como estava na última vez (sem o texto da busca).
    var filtro by remember { mutableStateOf(com.pt2vhf.repetidoras.core.FiltroSalvo.de(registro.filtroSalvo)) }
    LaunchedEffect(filtro.copy(texto = "")) { registro.filtroSalvo = com.pt2vhf.repetidoras.core.FiltroSalvo.paraJson(filtro).toString() }
    var selecionada by remember { mutableStateOf<String?>(null) }
    var foco by remember { mutableStateOf<String?>(null) } // repetidora a mostrar no mapa
    var confirmarSaida by remember { mutableStateOf(false) }
    var consulta by remember { mutableStateOf(false) } // item 21: consulta de indicativo
    var incluir by remember { mutableStateOf<Repetidora?>(null) } // item 25: modelo (mesmo local) ou VAZIA
    var incluirAberto by remember { mutableStateOf(false) }
    var inclusoes by remember { mutableIntStateOf(0) }
    var avisoInclusao by remember { mutableStateOf<String?>(null) }
    var abertura by rememberSaveable { mutableStateOf(true) }
    var trocarIndicativo by remember { mutableStateOf(false) }

    // Item 62: consulta as cargas das fontes durante a abertura, para o aviso já aparecer em seguida.
    var cargas by remember { mutableStateOf<List<CargaFonte>>(emptyList()) }
    var avisoFontes by remember { mutableStateOf<List<CargaFonte>>(emptyList()) }
    LaunchedEffect(Unit) {
        // Sem internet, fica para a próxima abertura.
        val lidas = withContext(Dispatchers.IO) { runCatching { Fontes.ler(Api.importacoes().getJSONArray("itens")) }.getOrNull() }
            ?: return@LaunchedEffect
        val vistas = registro.fontesAvisadas
        cargas = lidas
        avisoFontes = Fontes.aAvisar(lidas, vistas, java.time.LocalDate.now())
        // Primeira vez sem carga recente: guarda as antigas como vistas, para avisar só das próximas.
        if (vistas == null && avisoFontes.isEmpty()) registro.fontesAvisadas = lidas.map { it.chave }.toSet()
    }

    // Item 63: novos radioamadores do mês, também lidos durante a abertura. Sem internet, fica para a próxima.
    var novatos by remember { mutableStateOf<Novatos?>(null) }
    LaunchedEffect(token) {
        val t = token ?: return@LaunchedEffect
        val lidos = withContext(Dispatchers.IO) { runCatching { Novatos.ler(Api.novatos(t)) }.getOrNull() }
        novatos = Novatos.aMostrar(lidos, registro.novatosVistos)
    }

    LaunchedEffect(Unit) {
        delay(5_000) // abertura por 5 s (Alex, 18/12)
        abertura = false
    }
    if (abertura) {
        TelaAbertura()
        return
    }
    val cadastrado = indicativo != null || visitante
    if (!cadastrado || trocarIndicativo) {
        if (trocarIndicativo) BackHandler { trocarIndicativo = false }
        TelaIndicativo(
            atual = indicativo,
            onSalvar = {
                // Indicativo novo (ou saindo de visitante) pede novo login: o token é de uma conta.
                if (it != indicativo || visitante) { registro.token = null; token = null }
                registro.visitante = false; visitante = false
                onIndicativo(it); trocarIndicativo = false
            },
            onCancelar = if (cadastrado) ({ trocarIndicativo = false }) else null,
            onVisitante = if (visitante) null else ({
                registro.token = null; token = null
                registro.visitante = true; visitante = true
                trocarIndicativo = false
            }),
        )
        return
    }

    if (token == null) {
        TelaBaixando(if (visitante) "Confirme o seu e-mail para usar o app." else "Entre com o seu indicativo para usar o app.")
        DialogoLogin(registro, onFechar = null, onEntrou = { token = registro.token }, onTrocar = { trocarIndicativo = true })
        return
    }
    if (base == null) {
        TelaBaixando(
            erroBase ?: "Baixando as repetidoras do Brasil… É só na primeira vez.",
            carregando = erroBase == null,
            onTentar = if (erroBase != null) ({ tentativa++ }) else null,
        )
        return
    }

    val lista = base
    // Item 60: posição da rolagem da lista, mantida ao abrir o detalhe e ao trocar de aba.
    val estadoLista = androidx.compose.foundation.lazy.rememberLazyListState()
    val resultados = remember(lista, filtro, posicao, favoritas) {
        lista?.let { filtrar(it, filtro, posicao, favoritas) } ?: emptyList()
    }
    // Item 19: aviso das repetidoras licenciadas nos últimos 7 dias, uma vez para cada leva.
    val novas = remember(lista) { val hoje = java.time.LocalDate.now(); lista?.filter { Confiabilidade.nova(it, hoje) } ?: emptyList() }
    var avisoNovas by remember { mutableStateOf<List<Repetidora>>(emptyList()) }
    LaunchedEffect(novas) {
        val vistas = registro.novasAvisadas
        avisoNovas = novas.filter { it.chave !in vistas }
    }
    val ufs = remember(lista) { lista?.map { it.uf }?.filter { it.isNotBlank() }?.distinct()?.sorted() ?: emptyList() }
    val detalhe = selecionada?.let { chave -> lista?.firstOrNull { it.chave == chave } }

    if (detalhe != null) {
        BackHandler { selecionada = null }
        TelaDetalhe(
            detalhe,
            posicao,
            rumoGps,
            visitante = visitante,
            favorita = detalhe.chave in favoritas,
            onFavorita = {
                favoritas = if (detalhe.chave in favoritas) favoritas - detalhe.chave else favoritas + detalhe.chave
                registro.favoritas = favoritas
            },
            onAtualizada = { nova -> base = base?.let { armazem.atualizar(it, nova) } },
            onVerNoMapa = { foco = detalhe.chave; aba = 1; selecionada = null },
            onIncluir = { incluir = detalhe; incluirAberto = true; selecionada = null },
            onVoltar = { selecionada = null },
        )
        return
    }

    // Item 63: antes da tela principal e dos avisos, uma vez a cada rodada com novatos.
    novatos?.let { n ->
        val ok = { registro.novatosVistos = n.rodada; novatos = null }
        BackHandler(onBack = ok)
        TelaNovatos(n, onOk = ok)
        return
    }

    if (novaVersao != null) {
        AlertDialog(
            onDismissRequest = onAdiarAtualizacao,
            title = { Text("Nova versão disponível") },
            text = {
                Text(
                    buildAnnotatedString {
                        append("Há uma versão nova do PT2VHF Repetidoras" + (if (novaVersao.isNotEmpty()) " ($novaVersao)" else ""))
                        append(" na Google Play. Você está com a ")
                        versaoComData()
                        append(".")
                    },
                )
            },
            confirmButton = { TextButton(onClick = onAtualizar) { Text("Ir para a Play Store") } },
            dismissButton = { TextButton(onClick = onAdiarAtualizacao) { Text("Depois") } },
        )
    }

    if (consulta) DialogoConsulta(onFechar = { consulta = false })
    if (incluirAberto) {
        DialogoIncluir(
            incluir, posicao,
            onFechar = { incluirAberto = false; incluir = null },
            onIncluida = { aprovada ->
                incluirAberto = false; incluir = null; inclusoes++
                if (aprovada != null) {
                    base = base?.let { armazem.atualizar(it, aprovada) }
                    avisoInclusao = "Repetidora incluída. Obrigado!"
                } else {
                    avisoInclusao = "Repetidora enviada. Ela aparece para todos quando outros 2 colegas confirmarem."
                }
            },
        )
    }
    avisoInclusao?.let { texto ->
        AlertDialog(
            onDismissRequest = { avisoInclusao = null },
            title = { Text("Incluir repetidora") },
            text = { Text(texto) },
            confirmButton = { TextButton(onClick = { avisoInclusao = null }) { Text("OK") } },
        )
    }

    // Item 62: fecha só no OK, e cada carga aparece uma vez.
    if (avisoFontes.isNotEmpty() && novaVersao == null) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Base atualizada") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Novidades das fontes das repetidoras:")
                    Fontes.linhas(avisoFontes).forEach { Text("• $it") }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    registro.fontesAvisadas = cargas.map { it.chave }.toSet()
                    avisoFontes = emptyList()
                }) { Text("OK") }
            },
        )
    }

    if (avisoNovas.isNotEmpty() && novaVersao == null && avisoFontes.isEmpty()) {
        val n = avisoNovas.size
        fun marcar() { registro.novasAvisadas = registro.novasAvisadas + novas.map { it.chave }; avisoNovas = emptyList() }
        AlertDialog(
            onDismissRequest = { marcar() },
            title = { Text(if (n == 1) "Repetidora nova" else "$n repetidoras novas") },
            text = {
                Text(
                    (if (n == 1) "Uma repetidora foi licenciada" else "$n repetidoras foram licenciadas") + " nesta semana: " +
                        avisoNovas.take(5).joinToString(", ") { "${it.indicativo} (${it.cidade}-${it.uf})" } + if (n > 5) "…" else ".",
                )
            },
            confirmButton = { TextButton(onClick = { marcar(); filtro = Filtro(soNovas = true); aba = 0 }) { Text("Ver") } },
            dismissButton = { TextButton(onClick = { marcar() }) { Text("OK") } },
        )
    }

    // Item 11 do backlog: voltar na tela principal pergunta se quer fechar e, confirmando, fecha de fato.
    BackHandler { confirmarSaida = true }
    if (confirmarSaida) {
        AlertDialog(
            onDismissRequest = { confirmarSaida = false },
            title = { Text("Fechar o app?") },
            text = { Text("Deseja fechar o PT2VHF Repetidoras?") },
            confirmButton = { TextButton(onClick = { confirmarSaida = false; onFechar() }) { Text("Fechar") } },
            dismissButton = { TextButton(onClick = { confirmarSaida = false }) { Text("Cancelar") } },
        )
    }

    Scaffold(
        topBar = {
            // Itens 27 e 28: topo em linhas próprias (não quebra em telas estreitas) e botões com texto.
            Column(Modifier.fillMaxWidth().background(Barra).statusBarsPadding().padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "PT2VHF Repetidoras",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TextButton(onClick = { trocarIndicativo = true }) {
                        Text(indicativo?.takeIf { !visitante } ?: "Visitante", maxLines = 1)
                    }
                }
                if (lista != null) {
                    // Item 9 do backlog: quantidade de repetidoras cadastradas em destaque no topo.
                    Text(
                        "${numero(lista.size)} repetidoras cadastradas" +
                            if (filtro.ativo) " · ${numero(resultados.size)} no filtro" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Amarelo,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (sincronizando) {
                        Text("Atualizando com o site…", style = MaterialTheme.typography.labelSmall, color = TextoFraco)
                    }
                }
                if (!visitante) {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()).padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AssistChip(
                            onClick = { consulta = true },
                            label = { Text("Consulta radioamadores") },
                            leadingIcon = { Icon(Icons.Filled.Person, null, Modifier.size(18.dp)) },
                        )
                        AssistChip(
                            onClick = { incluir = null; incluirAberto = true },
                            label = { Text("Incluir repetidora") },
                            leadingIcon = { Icon(Icons.Filled.Add, null, Modifier.size(18.dp)) },
                        )
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = Barra) {
                NavigationBarItem(
                    selected = aba == 0, onClick = { aba = 0; foco = null },
                    icon = { Icon(Icons.AutoMirrored.Filled.List, null) }, label = { Text("Lista") },
                )
                NavigationBarItem(
                    selected = aba == 1, onClick = { aba = 1 },
                    icon = { Icon(Icons.Filled.Place, null) }, label = { Text("Mapa") },
                )
            }
        },
        containerColor = Fundo,
    ) { margens ->
        Box(Modifier.padding(margens).fillMaxSize()) {
            if (lista == null) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            } else {
                Column(Modifier.fillMaxSize()) {
                    PainelFiltros(filtro, ufs, temPosicao = posicao != null, temNovas = novas.isNotEmpty(), onMudar = { filtro = it })
                    if (!visitante) {
                        CartaoInclusoes(inclusoes) { aprovada -> base = base?.let { armazem.atualizar(it, aprovada) } }
                    }
                    if (aba == 0) {
                        TelaLista(resultados, posicao, rumoGps, temPermissao, onPedirLocalizacao, favoritas, onAbrir = { selecionada = it.chave }, estado = estadoLista)
                    } else {
                        val repFoco = foco?.let { chave -> lista.firstOrNull { it.chave == chave } }
                        TelaMapa(resultados, posicao, temPermissao, favoritas, repFoco, onAbrir = { selecionada = it.chave })
                    }
                }
            }
        }
    }
}

private fun numero(n: Int): String = java.text.NumberFormat.getIntegerInstance(java.util.Locale("pt", "BR")).format(n)

/** Tela de espera do primeiro download (ou do login), com erro e botão de tentar de novo. */
@Composable
private fun TelaBaixando(texto: String, carregando: Boolean = false, onTentar: (() -> Unit)? = null) {
    Box(Modifier.fillMaxSize().background(Fundo).safeDrawingPadding().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("PT2VHF Repetidoras", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge, color = Amarelo)
            if (carregando) CircularProgressIndicator()
            Text(texto, textAlign = TextAlign.Center)
            onTentar?.let { Button(onClick = it) { Text("Tentar de novo") } }
        }
    }
}
