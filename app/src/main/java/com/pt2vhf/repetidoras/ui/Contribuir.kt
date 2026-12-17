package com.pt2vhf.repetidoras.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pt2vhf.repetidoras.core.BaseRepetidoras
import com.pt2vhf.repetidoras.core.CampoCorrecao
import com.pt2vhf.repetidoras.core.EntradaHistorico
import com.pt2vhf.repetidoras.core.Historico
import com.pt2vhf.repetidoras.core.Repetidora
import com.pt2vhf.repetidoras.core.ShiftPadrao
import com.pt2vhf.repetidoras.core.MODOS
import com.pt2vhf.repetidoras.core.Dstar
import com.pt2vhf.repetidoras.core.formatarData
import com.pt2vhf.repetidoras.core.formatarMhz
import com.pt2vhf.repetidoras.data.Api
import com.pt2vhf.repetidoras.data.ErroApi
import com.pt2vhf.repetidoras.data.Registro
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Executa ações com o token do site; sem token (ou token recusado) pede o login e repete a ação depois.
 * Desenhe [Dialogo] na tela que usa.
 */
internal class ComLogin(
    private val registro: Registro,
    private val escopo: kotlinx.coroutines.CoroutineScope,
    private val onErro: (String) -> Unit,
) {
    var pendente by mutableStateOf<(suspend (String) -> Unit)?>(null)

    fun rodar(acao: suspend (String) -> Unit) {
        val token = registro.token
        if (token == null) { pendente = acao; return }
        escopo.launch {
            try {
                acao(token)
            } catch (e: ErroApi) {
                if (e.codigo == "token") { registro.token = null; pendente = acao } else onErro(e.message ?: "Erro no site.")
            } catch (_: Exception) {
                onErro("Sem conexão com o site. Tente de novo mais tarde.")
            }
        }
    }

    @Composable
    fun Dialogo() {
        val acao = pendente ?: return
        DialogoLogin(registro, onFechar = { pendente = null }, onEntrou = { pendente = null; rodar(acao) })
    }
}

@Composable
internal fun rememberComLogin(registro: Registro, onErro: (String) -> Unit): ComLogin {
    val escopo = rememberCoroutineScope()
    val erro = androidx.compose.runtime.rememberUpdatedState(onErro)
    return remember(registro) { ComLogin(registro, escopo) { erro.value(it) } }
}

/** Sugerir correção de frequência, tom, modo ou observação (vale quando 2 colegas confirmarem). */
@Composable
fun CartaoCorrecao(r: Repetidora, onAtualizada: (Repetidora) -> Unit, onEnviada: () -> Unit) {
    val contexto = LocalContext.current
    val registro = remember { Registro(contexto) }
    var aberto by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<String?>(null) }
    val comLogin = rememberComLogin(registro) { aviso = it }

    Card(colors = CardDefaults.cardColors(containerColor = Cartao)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Algum dado errado?", fontWeight = FontWeight.Bold)
            Text(
                "Sugira a correção de frequência, tom, modo ou observação. Ela vale quando outros 2 colegas confirmarem.",
                style = MaterialTheme.typography.bodySmall,
                color = TextoFraco,
            )
            OutlinedButton(onClick = { aviso = null; aberto = true }, enabled = r.num != null) { Text("Sugerir correção") }
            aviso?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }

    comLogin.Dialogo()
    if (aberto) {
        DialogoCorrecao(
            r,
            onFechar = { aberto = false },
            onEnviar = { campo, valor, comentario ->
                val num = r.num ?: return@DialogoCorrecao
                aberto = false
                comLogin.rodar { token ->
                    val resp = withContext(Dispatchers.IO) { Api.sugerir(token, num, campo.campo, valor, comentario) }
                    resp.optJSONObject("repetidora")?.let { onAtualizada(BaseRepetidoras.de(it)) }
                    val estado = resp.optJSONObject("historico")?.optString("estado")
                    aviso = if (estado == "aplicada") "Correção aplicada. Obrigado!"
                    else "Sugestão enviada. Ela vale quando outros 2 colegas confirmarem."
                    onEnviada()
                }
            },
        )
    }
}

private fun valorAtual(r: Repetidora, c: CampoCorrecao): String = when (c) {
    CampoCorrecao.ESCUTA -> formatarMhz(r.escuta)
    CampoCorrecao.TRANSMITE -> formatarMhz(r.transmite)
    CampoCorrecao.TOM -> r.tomHz?.let { String.format(java.util.Locale("pt", "BR"), "%.1f", it) } ?: ""
    CampoCorrecao.MODO -> r.modo ?: ""
    CampoCorrecao.OBS -> r.obs ?: ""
    CampoCorrecao.RPT1 -> r.rpt1 ?: (if (r.modo == "D-STAR") Dstar.rpt1(r.indicativo) ?: "" else "")
    CampoCorrecao.RPT2 -> r.rpt2 ?: (if (r.modo == "D-STAR") Dstar.rpt2(r.indicativo) ?: "" else "")
    CampoCorrecao.CONTATO -> r.contato ?: ""
    CampoCorrecao.RESPONSAVEL -> r.responsavel ?: ""
    CampoCorrecao.CONTATO_OBS -> r.contatoObs ?: ""
    CampoCorrecao.TIPO -> r.tipo ?: "repetidora"
}

@Composable
private fun DialogoCorrecao(r: Repetidora, onFechar: () -> Unit, onEnviar: (CampoCorrecao, String, String?) -> Unit) {
    var campo by remember { mutableStateOf(CampoCorrecao.TOM) }
    var valor by remember { mutableStateOf(valorAtual(r, CampoCorrecao.TOM)) }
    var comentario by remember { mutableStateOf("") }
    var erro by remember { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onFechar,
        title = { Text("Sugerir correção") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box {
                    AssistChip(onClick = { menu = true }, label = { Text(campo.nome) })
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        CampoCorrecao.entries.forEach { c ->
                            DropdownMenuItem(text = { Text(c.nome) }, onClick = {
                                menu = false; campo = c; valor = valorAtual(r, c); erro = null
                            })
                        }
                    }
                }
                Text("Atual: " + valorAtual(r, campo).ifBlank { "não informado" }, style = MaterialTheme.typography.bodySmall, color = TextoFraco)
                when (campo) {
                    // Item 39: tom escolhido na lista padrão ("Sem tom" primeiro).
                    CampoCorrecao.TOM -> CampoTom(valor) { valor = it; erro = null }
                    CampoCorrecao.MODO -> Box {
                        var menuModo by remember { mutableStateOf(false) }
                        AssistChip(onClick = { menuModo = true }, label = { Text("Modo: " + valor.ifBlank { "escolha" }) })
                        DropdownMenu(expanded = menuModo, onDismissRequest = { menuModo = false }) {
                            MODOS.forEach { m -> DropdownMenuItem(text = { Text(m) }, onClick = { menuModo = false; valor = m; erro = null }) }
                        }
                    }
                    else -> OutlinedTextField(
                        value = valor, onValueChange = { valor = it; erro = null },
                        label = { Text("Valor correto") },
                        singleLine = campo != CampoCorrecao.OBS,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = comentario, onValueChange = { comentario = it.take(500) },
                    label = { Text("Comentário (opcional)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                )
                // Item 33: avisa quando a correção deixa o shift fora do padrão da faixa.
                val v = valor.trim().replace(',', '.').toDoubleOrNull()
                val aviso = when {
                    v == null -> null
                    campo == CampoCorrecao.ESCUTA -> ShiftPadrao.aviso(v, r.transmite)
                    campo == CampoCorrecao.TRANSMITE -> ShiftPadrao.aviso(r.escuta, v)
                    else -> null
                }
                // Item 40: regra das subfaixas da Anatel.
                val regra = Historico.erroFrequencia(r, campo, valor)
                regra?.let { Text(it, color = Vermelho, style = MaterialTheme.typography.bodySmall) }
                    ?: aviso?.let { Text(it, color = Amarelo, style = MaterialTheme.typography.bodySmall) }
                erro?.let { Text(it, color = Vermelho) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                try {
                    if (campo == CampoCorrecao.TOM && valor.isBlank()) throw IllegalArgumentException("Sem tom: escreva no comentário que a repetidora não usa tom.")
                    Historico.erroFrequencia(r, campo, valor)?.let { throw IllegalArgumentException(it) }
                    val v = Historico.validar(campo, valor)
                    onEnviar(campo, v, comentario.trim().ifBlank { null })
                } catch (e: IllegalArgumentException) {
                    erro = e.message
                }
            }) { Text("Enviar") }
        },
        dismissButton = { TextButton(onClick = onFechar) { Text("Cancelar") } },
    )
}

/**
 * Observações e histórico (changelog) da repetidora, com o indicativo de quem fez cada coisa.
 * Sugestões pendentes podem ser confirmadas ou recusadas por outros colegas.
 */
@Composable
fun CartaoHistorico(r: Repetidora, recarregar: Int, visitante: Boolean, onAtualizada: (Repetidora) -> Unit) {
    val contexto = LocalContext.current
    val registro = remember { Registro(contexto) }
    var itens by remember(r.num) { mutableStateOf<List<EntradaHistorico>?>(null) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var versao by remember { mutableIntStateOf(0) }
    val comLogin = rememberComLogin(registro) { aviso = it }
    val eu = registro.indicativo
    var ficha by remember { mutableStateOf<String?>(null) }
    comLogin.Dialogo()
    ficha?.let { DialogoConsulta(it) { ficha = null } }

    LaunchedEffect(r.num, recarregar, versao) {
        val num = r.num ?: return@LaunchedEffect
        comLogin.rodar { token ->
            val resp = withContext(Dispatchers.IO) { Api.historico(token, num) }
            itens = Historico.lista(resp.optJSONArray("historico"))
        }
    }

    Card(colors = CardDefaults.cardColors(containerColor = Cartao)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Observações e histórico", fontWeight = FontWeight.Bold)
            val lista = itens
            when {
                r.num == null -> Text("Disponível depois da sincronização com o site.", color = TextoFraco)
                lista == null -> Text(aviso ?: "Carregando…", color = TextoFraco, style = MaterialTheme.typography.bodySmall)
                lista.isEmpty() -> Text("Nenhuma observação ainda. Seja o primeiro a aferir!", color = TextoFraco, style = MaterialTheme.typography.bodySmall)
                else -> lista.forEachIndexed { i, e ->
                    if (i > 0) HorizontalDivider()
                    ItemHistorico(
                        e,
                        podeVotar = !visitante && e.estado == "pendente" && e.id != null && e.indicativo != eu && (r.incluidaPor == null || r.incluidaPor != eu),
                        onAutor = if (visitante) null else ({ ficha = e.indicativo }),
                    ) { concorda ->
                        val id = e.id ?: return@ItemHistorico
                        comLogin.rodar { token ->
                            val resp = withContext(Dispatchers.IO) { Api.confirmar(token, id, concorda) }
                            resp.optJSONObject("repetidora")?.let { onAtualizada(BaseRepetidoras.de(it)) }
                            aviso = "Obrigado! Voto registrado."
                            versao++
                        }
                    }
                }
            }
            if (lista != null) aviso?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@Composable
private fun ItemHistorico(e: EntradaHistorico, podeVotar: Boolean, onAutor: (() -> Unit)?, onVotar: (Boolean) -> Unit) {
    val cor = when {
        e.tipo == "verificacao" && e.resultado == "no_ar" -> Verde
        e.tipo == "verificacao" && e.resultado == "fora_do_ar" -> Vermelho
        e.estado == "rejeitada" -> TextoFraco
        else -> MaterialTheme.colorScheme.onSurface
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(
            Historico.autor(e) + (if (e.criadoEm.isNotEmpty()) " · " + formatarData(e.criadoEm) else ""),
            modifier = if (onAutor != null) Modifier.clickable(onClick = onAutor) else Modifier,
            style = MaterialTheme.typography.labelMedium,
            color = Amarelo,
            fontWeight = FontWeight.Bold,
        )
        Text(
            Historico.descrever(e) + when (e.estado) {
                "pendente" -> " (aguardando confirmação${if (e.sim + e.nao > 0) ": ${e.sim} sim, ${e.nao} não" else ""})"
                "rejeitada" -> " (recusada)"
                else -> ""
            },
            color = cor,
        )
        Historico.comentario(e)?.let { Text("“$it”", style = MaterialTheme.typography.bodySmall, color = TextoFraco) }
        if (podeVotar) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { onVotar(true) }) { Text("Confirmo") }
                TextButton(onClick = { onVotar(false) }) { Text("Não confere") }
            }
        }
    }
}
