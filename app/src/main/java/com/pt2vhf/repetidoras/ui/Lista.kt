package com.pt2vhf.repetidoras.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pt2vhf.repetidoras.core.Banda
import com.pt2vhf.repetidoras.core.Confiabilidade
import com.pt2vhf.repetidoras.core.Selo as SeloConfianca
import com.pt2vhf.repetidoras.core.Filtro
import com.pt2vhf.repetidoras.core.FiltroSituacao
import com.pt2vhf.repetidoras.core.BANDAS_FILTRO
import com.pt2vhf.repetidoras.core.FiltroTipo
import com.pt2vhf.repetidoras.core.MODOS
import com.pt2vhf.repetidoras.core.Geo
import com.pt2vhf.repetidoras.core.Posicao
import com.pt2vhf.repetidoras.core.Repetidora
import com.pt2vhf.repetidoras.core.Resultado
import com.pt2vhf.repetidoras.core.anguloSeta
import com.pt2vhf.repetidoras.core.formatarMhz
import com.pt2vhf.repetidoras.core.formatarShift
import com.pt2vhf.repetidoras.core.formatarTom

private val RAIOS = listOf(null, 10, 25, 50, 100, 200, 500)

@Composable
fun PainelFiltros(filtro: Filtro, ufs: List<String>, temPosicao: Boolean, temNovas: Boolean, onMudar: (Filtro) -> Unit) {
    Column(Modifier.fillMaxWidth().background(Barra).padding(horizontal = 12.dp, vertical = 6.dp)) {
        OutlinedTextField(
            value = filtro.texto,
            onValueChange = { onMudar(filtro.copy(texto = it)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Indicativo, cidade ou frequência") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            trailingIcon = {
                if (filtro.texto.isNotEmpty()) {
                    IconButton(onClick = { onMudar(filtro.copy(texto = "")) }) { Icon(Icons.Filled.Clear, "Limpar") }
                }
            },
        )
        // Item 51: filtros em menus, na ordem Situação, Banda, Modo, UF, Distância e Favoritos. Um filtro que não
        // está com tudo marcado fica colorido, para mostrar que está filtrando.
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SeletorMarcavel("Situação", "Todas", FiltroSituacao.entries, { it.nome }, filtro.situacoes) { onMudar(filtro.copy(situacoes = it)) }
            SeletorMarcavel("Banda", "Todas", BANDAS_FILTRO.toList(), { it.nome }, filtro.bandas) { onMudar(filtro.copy(bandas = it)) }
            SeletorMarcavel("Modo", "Todos", MODOS, { it }, filtro.modos) { onMudar(filtro.copy(modos = it)) }
            // Item 53: Tipo (Todos, Repetidoras, Hotspot) no lugar do botão Hotspot.
            Seletor(
                rotulo = "Tipo",
                opcoes = FiltroTipo.entries,
                nome = { it.nome },
                filtrando = filtro.tipo != FiltroTipo.TODOS,
                marcada = filtro.tipo,
                onEscolher = { onMudar(filtro.copy(tipo = it)) },
            )
            Seletor(
                rotulo = "UF",
                opcoes = listOf<String?>(null) + ufs,
                nome = { it ?: "Todos os estados" },
                filtrando = filtro.uf != null,
                marcada = filtro.uf,
                onEscolher = { onMudar(filtro.copy(uf = it)) },
            )
            if (temPosicao || filtro.raioKm != null) {
                Seletor(
                    rotulo = "Distância",
                    opcoes = RAIOS,
                    nome = { it?.let { km -> "Até $km km" } ?: "Qualquer distância" },
                    filtrando = filtro.raioKm != null,
                    marcada = filtro.raioKm,
                    onEscolher = { onMudar(filtro.copy(raioKm = it)) },
                )
            }
            FilterChip(
                selected = filtro.soFavoritas,
                onClick = { onMudar(filtro.copy(soFavoritas = !filtro.soFavoritas)) },
                label = { Text("♥ Favoritas") },
            )
            if (temNovas || filtro.soNovas) {
                FilterChip(
                    selected = filtro.soNovas,
                    onClick = { onMudar(filtro.copy(soNovas = !filtro.soNovas)) },
                    label = { Text("Novas") },
                )
            }
            if (filtro.ativo) TextButton(onClick = { onMudar(Filtro(texto = filtro.texto)) }) { Text("Limpar filtros") }
        }
    }
}

/** Cores de um menu de filtro: destacado quando está filtrando. */
@Composable
private fun coresFiltro(filtrando: Boolean) =
    if (filtrando) AssistChipDefaults.assistChipColors(containerColor = Amarelo.copy(alpha = 0.22f), labelColor = Amarelo, trailingIconContentColor = Amarelo)
    else AssistChipDefaults.assistChipColors()

/**
 * Itens 44 e 51: menu de opções marcáveis (Situação, Banda, Modo); "[todasNome]" marca ou desmarca tudo. O menu fica
 * aberto para marcar várias.
 */
@Composable
private fun <T> SeletorMarcavel(
    titulo: String,
    todasNome: String,
    opcoes: List<T>,
    nome: (T) -> String,
    marcadas: Set<T>,
    onMudar: (Set<T>) -> Unit,
) {
    var aberto by remember { mutableStateOf(false) }
    val todas = opcoes.toSet()
    val tudo = marcadas.containsAll(todas)
    // Item 53: só o nome do filtro; o destaque mostra que está filtrando, sem listar as opções.
    val rotulo = titulo
    Box {
        AssistChip(
            onClick = { aberto = true },
            label = { Text(rotulo) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null) },
            colors = coresFiltro(!tudo),
        )
        DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
            DropdownMenuItem(
                text = { Text(todasNome) },
                leadingIcon = { Checkbox(checked = tudo, onCheckedChange = null) },
                onClick = { onMudar(if (tudo) emptySet() else todas) },
            )
            opcoes.forEach { op ->
                DropdownMenuItem(
                    text = { Text(nome(op)) },
                    leadingIcon = { Checkbox(checked = op in marcadas, onCheckedChange = null) },
                    onClick = { onMudar(if (op in marcadas) marcadas - op else marcadas + op) },
                )
            }
        }
    }
}

@Composable
private fun <T> Seletor(
    rotulo: String,
    opcoes: List<T>,
    nome: (T) -> String,
    filtrando: Boolean = false,
    marcada: T? = null,
    onEscolher: (T) -> Unit,
) {
    var aberto by remember { mutableStateOf(false) }
    Box {
        AssistChip(
            onClick = { aberto = true },
            label = { Text(rotulo) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null) },
            colors = coresFiltro(filtrando),
        )
        DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
            opcoes.forEach { op ->
                DropdownMenuItem(
                    text = { Text(nome(op)) },
                    leadingIcon = { RadioButton(selected = op == marcada, onClick = null) },
                    onClick = { aberto = false; onEscolher(op) },
                )
            }
        }
    }
}

@Composable
fun TelaLista(
    resultados: List<Resultado>,
    posicao: Posicao?,
    rumoGps: Float?,
    temPermissao: Boolean,
    onPedirLocalizacao: () -> Unit,
    favoritas: Set<String>,
    onAbrir: (Repetidora) -> Unit,
    // Item 60: o estado vem de fora para a lista voltar ao mesmo ponto depois do detalhe.
    estado: LazyListState = rememberLazyListState(),
) {
    // Seta de cada repetidora em relação à direção do aparelho (GPS em movimento, bússola parado).
    val rumoAparelho by rememberRumoAparelho(posicao, rumoGps)
    LazyColumn(
        Modifier.fillMaxSize(),
        state = estado,
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (posicao == null) {
            item {
                AvisoLocalizacao(temPermissao, onPedirLocalizacao)
            }
        }
        if (resultados.isEmpty()) {
            item {
                Text(
                    "Nenhuma repetidora com esses filtros.",
                    Modifier.padding(24.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(resultados, key = { it.repetidora.chave }) { r ->
            ItemRepetidora(r, r.repetidora.chave in favoritas, rumoAparelho, onAbrir)
        }
    }
}

@Composable
private fun AvisoLocalizacao(temPermissao: Boolean, onPedirLocalizacao: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Cartao)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.LocationOn, null, tint = Amarelo)
            Spacer(Modifier.width(8.dp))
            Text(
                if (temPermissao) "Procurando sua posição… Enquanto isso, a lista está por estado e cidade."
                else "Permita a localização para ver as repetidoras mais próximas.",
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (!temPermissao) TextButton(onClick = onPedirLocalizacao) { Text("Permitir") }
        }
    }
}

@Composable
private fun ItemRepetidora(r: Resultado, favorita: Boolean, rumoAparelho: Float?, onAbrir: (Repetidora) -> Unit) {
    val rep = r.repetidora
    // Fora do ar: esmaecida (item 12 do backlog).
    Card(
        Modifier.fillMaxWidth().alpha(if (r.confianca.selo == SeloConfianca.PROVAVELMENTE_FORA) 0.45f else 1f).clickable { onAbrir(rep) },
        colors = CardDefaults.cardColors(containerColor = Cartao),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (favorita) Text("♥ ", color = Vermelho, style = MaterialTheme.typography.titleMedium)
                    SinalSelo(r.confianca.selo)
                    Text(rep.indicativo, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.width(8.dp))
                    Selo(rep.banda.nome)
                    // Item 58: selo de todos os modos, inclusive FM (sem modo informado conta como FM).
                    rep.modosFiltro.forEach {
                        Spacer(Modifier.width(4.dp))
                        // Item 38: D-STAR com o módulo (ex.: "D-STAR B").
                        Selo(if (it == "D-STAR") "D-STAR ${rep.moduloDstar ?: "B"}" else it)
                    }
                    // Item 43: selo Hotspot junto dos modos.
                    if (rep.hotspot) {
                        Spacer(Modifier.width(4.dp))
                        Selo("Hotspot")
                    }
                    if (Confiabilidade.nova(rep, java.time.LocalDate.now())) {
                        Spacer(Modifier.width(4.dp))
                        Selo("Nova")
                    }
                    if (rep.satelite) {
                        Spacer(Modifier.width(4.dp))
                        Selo("Satélite")
                    }
                }
                Text(
                    "${formatarMhz(rep.escuta)} MHz  ${formatarShift(rep.shift)}" +
                        (rep.tomHz?.let { "  Tom ${formatarTom(it)}" } ?: ""),
                    fontFamily = FontFamily.Monospace,
                    color = Amarelo,
                    style = MaterialTheme.typography.titleMedium,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Item 32: estrelas de 1 a 5, para ver a confiança de relance.
                    Estrelinhas(r.estrelas)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "${rep.cidade} – ${rep.uf}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (r.distanciaKm != null && r.rumoGraus != null) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(Geo.formatarDistancia(r.distanciaKm), fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Seta(anguloSeta(r.rumoGraus, rumoAparelho?.toDouble()).toFloat())
                        Spacer(Modifier.width(4.dp))
                        Text(Geo.pontoCardeal(r.rumoGraus), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** Item 32: [n] estrelas amarelas cheias de 5. */
@Composable
fun Estrelinhas(n: Int, grande: Boolean = false) {
    Text(
        // Item 41: só as estrelas preenchidas.
        "★".repeat(n.coerceIn(0, 5)),
        color = Amarelo,
        style = if (grande) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelMedium,
    )
}

@Composable
fun Selo(texto: String) {
    Text(
        texto,
        Modifier.background(Azul.copy(alpha = 0.25f), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 1.dp),
        style = MaterialTheme.typography.labelSmall,
    )
}

/**
 * Selo de confiança (itens 13 e 20 do backlog): verde confirmada, amarelo sem confirmação recente,
 * vermelho provavelmente fora. Nunca aferida só aparece com texto (cinza).
 */
@Composable
fun SinalSelo(selo: SeloConfianca, comTexto: Boolean = false) {
    val (simbolo, texto, cor) = when (selo) {
        SeloConfianca.CONFIRMADA -> Triple("✔", "Confirmada", Verde)
        SeloConfianca.SEM_RECENTE -> Triple("?", "Sem confirmação recente", Amarelo)
        SeloConfianca.PROVAVELMENTE_FORA -> Triple("✖", "Provavelmente fora", Vermelho)
        SeloConfianca.NUNCA_AFERIDA -> if (comTexto) Triple("–", "Nunca aferida", TextoFraco) else return
    }
    Text(
        if (comTexto) "$simbolo $texto" else simbolo,
        Modifier
            .padding(end = 6.dp)
            .background(cor.copy(alpha = 0.22f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 1.dp),
        color = cor,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.labelMedium,
    )
}
