package com.pt2vhf.repetidoras.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pt2vhf.repetidoras.core.BaseRepetidoras
import com.pt2vhf.repetidoras.core.Dstar
import com.pt2vhf.repetidoras.core.Inclusao
import com.pt2vhf.repetidoras.core.MODOS
import com.pt2vhf.repetidoras.core.NovaRepetidora
import com.pt2vhf.repetidoras.core.Posicao
import com.pt2vhf.repetidoras.core.Repetidora
import com.pt2vhf.repetidoras.core.ShiftPadrao
import com.pt2vhf.repetidoras.core.FaixasAnatel
import com.pt2vhf.repetidoras.core.TONS_CTCSS
import com.pt2vhf.repetidoras.core.formatarMhz
import com.pt2vhf.repetidoras.core.formatarShift
import androidx.compose.ui.focus.onFocusChanged
import com.pt2vhf.repetidoras.core.formatarData
import com.pt2vhf.repetidoras.data.Api
import com.pt2vhf.repetidoras.data.ErroApi
import com.pt2vhf.repetidoras.data.Registro
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/** Shifts mais comuns, em MHz (transmissão = escuta + shift). */
// Item 34: com a unidade, para não parecer kHz.

/**
 * Item 25: incluir uma repetidora nova, com coordenadas ou grid. Ela fica pendente até 2 colegas confirmarem
 * (quem incluiu não confirma nem afere: contraprova).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DialogoIncluir(modelo: Repetidora?, posicao: Posicao?, onFechar: () -> Unit, onIncluida: (aprovada: Repetidora?) -> Unit) {
    val contexto = LocalContext.current
    val registro = remember { Registro(contexto) }
    var erro by remember { mutableStateOf<String?>(null) }
    var enviando by remember { mutableStateOf(false) }
    val comLogin = rememberComLogin(registro) { erro = it; enviando = false }

    var indicativo by remember { mutableStateOf(modelo?.indicativo ?: "") }
    var escuta by remember { mutableStateOf("") }
    var transmite by remember { mutableStateOf("") }
    var shift by remember { mutableStateOf<Double?>(null) }
    var shiftManual by remember { mutableStateOf(false) } // escolhido pelo usuário (chip)
    var tom by remember { mutableStateOf("") }
    var modo by remember { mutableStateOf("FM") }
    var cidade by remember { mutableStateOf(modelo?.cidade ?: "") }
    var uf by remember { mutableStateOf(modelo?.uf ?: "") }
    var local by remember {
        mutableStateOf(modelo?.let { String.format(Locale.ROOT, "%.5f, %.5f", it.lat, it.lon) } ?: "")
    }
    var satelite by remember { mutableStateOf(false) }
    var potencia by remember { mutableStateOf("") }
    var altura by remember { mutableStateOf("") }
    var obs by remember { mutableStateOf("") }
    var comentario by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf("repetidora") }
    var modulo by remember { mutableStateOf("B") }
    var rpt1 by remember { mutableStateOf("") } // vazio = calculado pelo indicativo e módulo
    var rpt2 by remember { mutableStateOf("") }
    var contato by remember { mutableStateOf("") }
    var contatoObs by remember { mutableStateOf("") }
    var responsavel by remember { mutableStateOf("") }

    // Item 33: sem shift escolhido, usa o padrão da faixa; com shift escolhido, aplica-o.
    fun aplicarShift() {
        val e = escuta.trim().replace(',', '.').toDoubleOrNull() ?: return
        val s = if (shiftManual) shift ?: return
        // APRS (digipeater) é simplex.
        else if (modo == "APRS") 0.0.also { shift = 0.0 }
        else (ShiftPadrao.de(e) ?: return).also { p -> shift = p }
        Inclusao.comShift(escuta, s)?.let { transmite = it }
    }
    val avisoShift = run {
        val e = escuta.trim().replace(',', '.').toDoubleOrNull()
        val t = transmite.trim().replace(',', '.').toDoubleOrNull()
        if (e != null && t != null) ShiftPadrao.aviso(e, t) else null
    }
    // Item 40: subfaixas da Anatel; simplex só para hotspot digital ou APRS.
    val erroRegra = run {
        val e = escuta.trim().replace(',', '.').toDoubleOrNull()
        val t = transmite.trim().replace(',', '.').toDoubleOrNull()
        if (e != null && t != null) FaixasAnatel.erro(e, t, tipo, modo) else null
    }
    val simplexOk = FaixasAnatel.simplexPermitido(tipo, modo)

    comLogin.Dialogo()
    AlertDialog(
        onDismissRequest = { if (!enviando) onFechar() },
        title = { Text("Incluir repetidora ou hotspot") },
        text = {
            Column(
                Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "Ela aparece para todos depois que outros 2 colegas confirmarem. Quem inclui não afere a própria inclusão (contraprova).",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoFraco,
                )
                // Item 37: repetidora ou hotspot (vale para qualquer modo).
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = tipo == "repetidora", onClick = { tipo = "repetidora" }, label = { Text("Repetidora") })
                    FilterChip(selected = tipo == "hotspot", onClick = { tipo = "hotspot" }, label = { Text("Hotspot (pequeno alcance)") })
                }
                OutlinedTextField(indicativo, { indicativo = it.uppercase() }, label = { Text("Indicativo") }, singleLine = true)
                OutlinedTextField(
                    escuta, { escuta = it; aplicarShift() },
                    label = { Text("Escuta (MHz)") }, singleLine = true,
                    // Item 46: ao sair do campo, a frequência fica completa, com 3 casas (147.180).
                    modifier = Modifier.onFocusChanged { f -> if (!f.isFocused) completar(escuta)?.let { escuta = it } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                Text("Shift", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Item 46: só os shifts que a banda permite pela Anatel (e simplex quando vale).
                    FaixasAnatel.opcoesShift(escuta.trim().replace(',', '.').toDoubleOrNull(), simplexOk).forEach { s ->
                        FilterChip(
                            selected = shift == s, onClick = { shift = s; shiftManual = true; aplicarShift() },
                            label = { Text(if (s == 0.0) "Simplex" else formatarShift(s)) },
                        )
                    }
                }
                OutlinedTextField(
                    transmite, { transmite = it; shift = null; shiftManual = true },
                    label = { Text("Transmissão (MHz)") }, singleLine = true,
                    modifier = Modifier.onFocusChanged { f -> if (!f.isFocused) completar(transmite)?.let { transmite = it } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                run {
                    val e = escuta.trim().replace(',', '.').toDoubleOrNull()
                    val t = transmite.trim().replace(',', '.').toDoubleOrNull()
                    if (e != null && t != null) {
                        Text("Shift: ${formatarShift(t - e)}", style = MaterialTheme.typography.bodySmall, color = TextoFraco)
                    }
                }
                erroRegra?.let { Text(it, color = Vermelho, style = MaterialTheme.typography.bodySmall) }
                    ?: avisoShift?.let { Text(it, color = Amarelo, style = MaterialTheme.typography.bodySmall) }
                if (!simplexOk) {
                    Text(
                        "Simplex só para hotspot de modo digital (D-STAR, DMR, C4FM, APRS) ou digipeater APRS.",
                        style = MaterialTheme.typography.bodySmall, color = TextoFraco,
                    )
                }
                Text("Modo", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MODOS.forEach { m -> FilterChip(selected = modo == m, onClick = { modo = m; aplicarShift() }, label = { Text(m) }) }
                }
                if (modo == "D-STAR") {
                    // Item 35: RPT1 (módulo no 8º caractere) e RPT2 (G no 8º), calculados pelo indicativo.
                    Text("Módulo D-STAR", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Dstar.MODULOS.forEach { m -> FilterChip(selected = modulo == m, onClick = { modulo = m; rpt1 = "" }, label = { Text(m) }) }
                    }
                    OutlinedTextField(
                        rpt1.ifEmpty { Dstar.rpt1(indicativo, modulo) ?: "" }, { rpt1 = it.uppercase().take(8) },
                        label = { Text("RPT1") }, singleLine = true,
                    )
                    OutlinedTextField(
                        rpt2.ifEmpty { Dstar.rpt2(indicativo) ?: "" }, { rpt2 = it.uppercase().take(8) },
                        label = { Text("RPT2") }, singleLine = true,
                    )
                }
                if (modo == "FM") {
                    CampoTom(tom) { tom = it }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(cidade, { cidade = it }, label = { Text("Cidade") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        uf, { uf = it.uppercase().take(2) }, label = { Text("UF") }, singleLine = true,
                        modifier = Modifier.weight(0.45f),
                    )
                }
                OutlinedTextField(
                    local, { local = it },
                    label = { Text("Posição: lat, lon ou grid") },
                    placeholder = { Text("-15,79, -47,88 ou GH64be") },
                    singleLine = true,
                )
                if (posicao != null) {
                    TextButton(onClick = { local = String.format(Locale.ROOT, "%.5f, %.5f", posicao.lat, posicao.lon) }) {
                        Text("Usar a minha posição")
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(satelite, { satelite = it })
                    Text("Ligação via satélite")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        potencia, { potencia = it }, label = { Text("Potência (W)") }, singleLine = true, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    OutlinedTextField(
                        altura, { altura = it }, label = { Text("Altura (m)") }, singleLine = true, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                }
                OutlinedTextField(obs, { obs = it }, label = { Text("Observação (aparece na repetidora)") })
                // Item 47: indicativo do responsável (opcional), antes do contato.
                OutlinedTextField(responsavel, { responsavel = it.uppercase().take(12) }, label = { Text("Responsável (indicativo, opcional)") }, singleLine = true)
                // Item 36: contato do responsável.
                OutlinedTextField(contato, { contato = it.take(120) }, label = { Text("Contato do responsável (e-mail ou telefone)") }, singleLine = true)
                OutlinedTextField(contatoObs, { contatoObs = it.take(500) }, label = { Text("Observação do responsável") })
                OutlinedTextField(comentario, { comentario = it }, label = { Text("Comentário para quem for confirmar") })
                erro?.let { Text(it, color = Vermelho, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(enabled = !enviando, onClick = {
                val corpo = try {
                    Inclusao.corpo(
                        NovaRepetidora(
                            indicativo, escuta, transmite, if (modo == "FM") tom else "", modo, cidade, uf, local,
                            satelite, potencia, altura, obs, comentario,
                            tipo = tipo,
                            rpt1 = rpt1.ifEmpty { Dstar.rpt1(indicativo, modulo) ?: "" },
                            rpt2 = rpt2,
                            contato = contato, contatoObs = contatoObs, responsavel = responsavel,
                        ),
                    )
                } catch (e: IllegalArgumentException) {
                    erro = e.message; return@TextButton
                }
                erro = null
                comLogin.rodar { token ->
                    enviando = true
                    try {
                        val resp = withContext(Dispatchers.IO) { Api.incluir(token, corpo) }
                        enviando = false
                        // Moderador/admin aplica na hora; para os demais ela volta "removida" até 2 confirmações.
                        val o = resp.optJSONObject("repetidora")
                        onIncluida(o?.takeIf { !it.optBoolean("removida", true) }?.let { BaseRepetidoras.de(it) })
                    } catch (e: ErroApi) {
                        enviando = false
                        if (e.codigo == "token") throw e
                        erro = if (e.codigo == "existe") "Essa repetidora já está na base (mesmo indicativo, frequências e local)."
                        else e.message ?: "Erro no site."
                    }
                }
            }) { Text(if (enviando) "Enviando…" else "Incluir") }
        },
        dismissButton = { TextButton(enabled = !enviando, onClick = onFechar) { Text("Cancelar") } },
    )
}

/** Inclusão pendente vinda do pendentes.php. */
private class InclusaoPendente(val id: Long, val autor: String, val comentario: String?, val criadoEm: String, val sim: Int, val nao: Int, val r: Repetidora)

/**
 * Cartão com as inclusões aguardando confirmação (item 25). Quem incluiu não vê os botões de voto.
 * [recarregar] muda quando o usuário inclui uma.
 */
@Composable
fun CartaoInclusoes(recarregar: Int, onAprovada: (Repetidora) -> Unit) {
    val contexto = LocalContext.current
    val registro = remember { Registro(contexto) }
    var itens by remember { mutableStateOf<List<InclusaoPendente>>(emptyList()) }
    var aberto by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var versao by remember { mutableIntStateOf(0) }
    val comLogin = rememberComLogin(registro) { aviso = it }
    val eu = registro.indicativo

    LaunchedEffect(recarregar, versao) {
        itens = try {
            val resp = withContext(Dispatchers.IO) { Api.pendentesTodas(registro.token) }
            val arr = resp.optJSONArray("pendentes")
            (0 until (arr?.length() ?: 0)).mapNotNull { i ->
                val o = arr!!.optJSONObject(i) ?: return@mapNotNull null
                if (o.optString("acao") != "inclusao") return@mapNotNull null
                val rep = o.optJSONObject("repetidora") ?: return@mapNotNull null
                InclusaoPendente(
                    o.optLong("historico_id"), o.optString("indicativo"),
                    o.optString("comentario").takeIf { it.isNotBlank() && it != "null" },
                    o.optString("criado_em"), o.optInt("sim"), o.optInt("nao"), BaseRepetidoras.de(rep),
                )
            }
        } catch (_: Exception) {
            itens
        }
    }
    if (itens.isEmpty()) return

    Card(colors = CardDefaults.cardColors(containerColor = Cartao), modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (itens.size == 1) "1 repetidora nova aguardando confirmação" else "${itens.size} repetidoras novas aguardando confirmação",
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
            )
            TextButton(onClick = { aviso = null; aberto = true }) { Text("Ver") }
        }
    }

    comLogin.Dialogo()
    if (aberto) {
        AlertDialog(
            onDismissRequest = { aberto = false },
            title = { Text("Inclusões pendentes") },
            text = {
                Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Confirme só se você conhece a repetidora e os dados conferem.",
                        style = MaterialTheme.typography.bodySmall, color = TextoFraco,
                    )
                    itens.forEachIndexed { i, p ->
                        if (i > 0) HorizontalDivider()
                        val r = p.r
                        Text("${r.indicativo} · ${r.cidade}-${r.uf}", fontWeight = FontWeight.Bold)
                        Text(
                            "Escuta ${formatarMhz(r.escuta)} · transmite ${formatarMhz(r.transmite)}" +
                                (r.modo?.let { " · $it" } ?: "") + (r.tomHz?.let { " · tom ${String.format(Locale("pt", "BR"), "%.1f", it)}" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        r.obs?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        Text(
                            "Incluída por ${p.autor}" + (if (p.criadoEm.isNotEmpty()) " em ${formatarData(p.criadoEm)}" else "") +
                                (if (p.sim + p.nao > 0) " · ${p.sim} sim, ${p.nao} não" else ""),
                            style = MaterialTheme.typography.labelSmall, color = Amarelo,
                        )
                        p.comentario?.let { Text("“$it”", style = MaterialTheme.typography.bodySmall, color = TextoFraco) }
                        if (p.autor == eu || (r.incluidaPor != null && r.incluidaPor == eu)) {
                            Text("Você incluiu: a confirmação fica com outros colegas.", style = MaterialTheme.typography.bodySmall, color = TextoFraco)
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(true to "Confirmo", false to "Não confere").forEach { (concorda, nome) ->
                                    OutlinedButton(onClick = {
                                        comLogin.rodar { token ->
                                            val resp = withContext(Dispatchers.IO) { Api.confirmar(token, p.id, concorda) }
                                            resp.optJSONObject("repetidora")?.let { o ->
                                                val nova = BaseRepetidoras.de(o)
                                                if (!o.optBoolean("removida", false)) onAprovada(nova)
                                            }
                                            aviso = "Obrigado! Voto registrado."
                                            versao++
                                        }
                                    }) { Text(nome) }
                                }
                            }
                        }
                    }
                    aviso?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = { TextButton(onClick = { aberto = false }) { Text("Fechar") } },
        )
    }
}

/** "147.18" → "147.180"; null se não for número. */
private fun completar(f: String): String? = f.trim().replace(',', '.').toDoubleOrNull()?.let { formatarMhz(it) }

/** Item 39: tom CTCSS escolhido na lista padrão; a primeira opção é "Sem tom" (valor vazio). */
@Composable
internal fun CampoTom(valor: String, onMudar: (String) -> Unit) {
    var aberto by remember { mutableStateOf(false) }
    val hz = valor.trim().replace(',', '.').toDoubleOrNull()
    Box {
        OutlinedButton(onClick = { aberto = true }) {
            Text("Tom CTCSS: " + (hz?.let { String.format(Locale("pt", "BR"), "%.1f Hz", it) } ?: "sem tom"))
            Icon(Icons.Filled.ArrowDropDown, null)
        }
        DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }, modifier = Modifier.heightIn(max = 360.dp)) {
            DropdownMenuItem(text = { Text("Sem tom") }, onClick = { aberto = false; onMudar("") })
            TONS_CTCSS.forEach { t ->
                DropdownMenuItem(
                    text = { Text(String.format(Locale("pt", "BR"), "%.1f", t)) },
                    onClick = { aberto = false; onMudar(String.format(Locale.ROOT, "%.1f", t)) },
                )
            }
        }
    }
}
