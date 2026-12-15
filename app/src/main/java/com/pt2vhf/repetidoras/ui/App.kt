package com.pt2vhf.repetidoras.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.font.FontWeight
import com.pt2vhf.repetidoras.core.Filtro
import com.pt2vhf.repetidoras.core.Posicao
import com.pt2vhf.repetidoras.core.Repetidora
import com.pt2vhf.repetidoras.core.filtrar
import com.pt2vhf.repetidoras.data.Base
import com.pt2vhf.repetidoras.data.Registro
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRepetidoras(
    posicao: Posicao?,
    rumoGps: Float?,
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
    var favoritas by remember { mutableStateOf(registro.favoritas) }
    var sincronizando by remember { mutableStateOf(false) }

    // Base local na hora (funciona sem internet); depois busca no site o que mudou.
    LaunchedEffect(Unit) {
        val local = withContext(Dispatchers.IO) { armazem.carregar() }
        base = local
        sincronizando = true
        val nova = withContext(Dispatchers.IO) { runCatching { armazem.sincronizar(local) }.getOrNull() }
        if (nova != null) base = nova
        sincronizando = false
    }
    var aba by rememberSaveable { mutableIntStateOf(0) }
    var filtro by remember { mutableStateOf(Filtro()) }
    var selecionada by remember { mutableStateOf<String?>(null) }
    var foco by remember { mutableStateOf<String?>(null) } // repetidora a mostrar no mapa
    var confirmarSaida by remember { mutableStateOf(false) }
    var abertura by rememberSaveable { mutableStateOf(true) }
    var trocarIndicativo by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(2_000)
        abertura = false
    }
    if (abertura) {
        TelaAbertura()
        return
    }
    if (indicativo == null || trocarIndicativo) {
        if (trocarIndicativo) BackHandler { trocarIndicativo = false }
        TelaIndicativo(
            atual = indicativo,
            onSalvar = { onIndicativo(it); trocarIndicativo = false },
            onCancelar = if (indicativo != null) ({ trocarIndicativo = false }) else null,
        )
        return
    }

    val lista = base
    val resultados = remember(lista, filtro, posicao, favoritas) {
        lista?.let { filtrar(it, filtro, posicao, favoritas) } ?: emptyList()
    }
    val ufs = remember(lista) { lista?.map { it.uf }?.filter { it.isNotBlank() }?.distinct()?.sorted() ?: emptyList() }
    val detalhe = selecionada?.let { chave -> lista?.firstOrNull { it.chave == chave } }

    if (detalhe != null) {
        BackHandler { selecionada = null }
        TelaDetalhe(
            detalhe,
            posicao,
            rumoGps,
            favorita = detalhe.chave in favoritas,
            onFavorita = {
                favoritas = if (detalhe.chave in favoritas) favoritas - detalhe.chave else favoritas + detalhe.chave
                registro.favoritas = favoritas
            },
            onAtualizada = { nova -> base = base?.let { armazem.atualizar(it, nova) } },
            onVerNoMapa = { foco = detalhe.chave; aba = 1; selecionada = null },
            onVoltar = { selecionada = null },
        )
        return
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
            TopAppBar(
                title = {
                    Column {
                        Text("PT2VHF Repetidoras", fontWeight = FontWeight.Bold)
                        if (lista != null) {
                            // Item 9 do backlog: quantidade de repetidoras cadastradas em destaque no topo.
                            Text(
                                "${numero(lista.size)} repetidoras cadastradas" +
                                    if (filtro.ativo) " · ${numero(resultados.size)} no filtro" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Amarelo,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (sincronizando) {
                                Text("Atualizando com o site…", style = MaterialTheme.typography.labelSmall, color = TextoFraco)
                            }
                        }
                    }
                },
                actions = {
                    TextButton(onClick = { trocarIndicativo = true }) { Text(indicativo) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Barra),
            )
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
                    PainelFiltros(filtro, ufs, temPosicao = posicao != null, onMudar = { filtro = it })
                    if (aba == 0) {
                        TelaLista(resultados, posicao, rumoGps, temPermissao, onPedirLocalizacao, favoritas, onAbrir = { selecionada = it.chave })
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
