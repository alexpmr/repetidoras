package com.pt2vhf.repetidoras.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pt2vhf.repetidoras.core.Indicativo
import com.pt2vhf.repetidoras.core.formatarData
import com.pt2vhf.repetidoras.data.Api
import com.pt2vhf.repetidoras.data.ErroApi
import com.pt2vhf.repetidoras.data.Registro
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Consulta de radioamadores (item 21): só pelo indicativo exato, só para radioamador logado.
 * Mostra nome, cidade, UF, classe e situação da licença; nunca CPF nem Fistel. Fonte: Anatel.
 */
@Composable
fun DialogoConsulta(inicial: String? = null, onFechar: () -> Unit) {
    var texto by remember { mutableStateOf(inicial ?: "") }
    var consultar by remember { mutableStateOf(inicial?.let { Indicativo.normalizar(it) }) }
    var erroTexto by remember { mutableStateOf(false) }

    fun buscar() {
        val call = Indicativo.normalizar(texto)
        if (call == null) erroTexto = true else consultar = call
    }

    AlertDialog(
        onDismissRequest = onFechar,
        title = { Text("Consultar indicativo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = texto,
                    onValueChange = { texto = it.uppercase().trim(); erroTexto = false },
                    singleLine = true,
                    label = { Text("Indicativo") },
                    placeholder = { Text("PY2XYZ") },
                    isError = erroTexto,
                    supportingText = { if (erroTexto) Text("Indicativo inválido") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { buscar() }),
                )
                consultar?.let { Ficha(it) }
            }
        },
        confirmButton = { TextButton(onClick = { buscar() }) { Text("Consultar") } },
        dismissButton = { TextButton(onClick = onFechar) { Text("Fechar") } },
    )
}

@Composable
private fun Ficha(indicativo: String) {
    val contexto = LocalContext.current
    val registro = remember { Registro(contexto) }
    var ficha by remember(indicativo) { mutableStateOf<JSONObject?>(null) }
    var erro by remember(indicativo) { mutableStateOf<String?>(null) }

    LaunchedEffect(indicativo) {
        val token = registro.token
        if (token == null) { erro = "Entre no app de novo para consultar."; return@LaunchedEffect }
        try {
            ficha = withContext(Dispatchers.IO) { Api.callbook(token, indicativo) }
        } catch (e: ErroApi) {
            erro = when (e.codigo) {
                "nao_encontrado" -> "$indicativo não encontrado."
                "radioamador" -> "A consulta é exclusiva para radioamadores."
                "limite" -> "Limite de consultas de hoje atingido. Tente amanhã."
                else -> e.message
            }
        } catch (_: Exception) {
            erro = "Sem conexão com o site. Tente de novo mais tarde."
        }
    }

    val f = ficha
    when {
        erro != null -> Text(erro ?: "", color = Vermelho)
        f == null -> CircularProgressIndicator()
        else -> Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            HorizontalDivider()
            Text(f.optString("indicativo", indicativo), fontWeight = FontWeight.Bold, color = Amarelo, style = MaterialTheme.typography.titleMedium)
            fun texto(n: String): String? = if (f.isNull(n)) null else f.optString(n).trim().ifBlank { null }
            val local = listOfNotNull(texto("cidade"), texto("uf")).joinToString(" – ").ifBlank { null }
            listOf(
                "Nome" to texto("nome"),
                "Local" to local,
                "Classe" to texto("classe"),
                "Licença" to texto("situacao"),
                "Validade" to texto("validade")?.let(::formatarData),
            ).forEach { (rotulo, valor) -> if (valor != null) LinhaFicha(rotulo, valor) }
            Text("Fonte: Anatel", style = MaterialTheme.typography.labelSmall, color = TextoFraco)
        }
    }
}

@Composable
private fun LinhaFicha(rotulo: String, valor: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(rotulo, color = TextoFraco)
        Text(valor, Modifier.weight(1f), fontWeight = FontWeight.Medium, textAlign = TextAlign.End)
    }
}
