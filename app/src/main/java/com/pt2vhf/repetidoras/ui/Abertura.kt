package com.pt2vhf.repetidoras.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.pt2vhf.repetidoras.BuildConfig
import com.pt2vhf.repetidoras.R
import com.pt2vhf.repetidoras.core.Indicativo

val AzulAbertura = Color(0xFF023369)

/** Versão do app com a data em que foi gerada entre parênteses, em fonte menor (item 61). */
fun AnnotatedString.Builder.versaoComData() {
    append(BuildConfig.VERSION_NAME)
    withStyle(SpanStyle(fontSize = 0.8.em)) { append(" (${BuildConfig.VERSION_DATE})") }
}

/** Tela de abertura (item 7 do backlog). */
@Composable
fun TelaAbertura() {
    Box(Modifier.fillMaxSize().background(AzulAbertura)) {
        Image(
            painterResource(R.drawable.splash),
            contentDescription = "PT2VHF Repetidoras",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        // Item 23: versão do app na abertura. Item 48: no canto de cima, longe do "Powered by PT2VHF" da imagem.
        Text(
            buildAnnotatedString {
                append("versão ")
                versaoComData()
            },
            Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(top = 8.dp, end = 12.dp),
            color = Color.White,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

/**
 * Cadastro obrigatório do indicativo (item 8 do backlog). Sem indicativo válido não há como seguir.
 * Com [atual] preenchido, serve para trocar o indicativo, e aí pode cancelar.
 */
@Composable
fun TelaIndicativo(
    atual: String?,
    onSalvar: (String) -> Unit,
    onCancelar: (() -> Unit)? = null,
    onVisitante: (() -> Unit)? = null,
) {
    var texto by remember { mutableStateOf(atual ?: "") }
    var erro by remember { mutableStateOf(false) }
    fun salvar() {
        val call = Indicativo.normalizar(texto)
        if (call == null) erro = true else onSalvar(call)
    }
    // Surface dá a cor de texto clara; imePadding + rolagem mantêm o campo e o botão acima do teclado
    // (o Android 15+ desenha o app de ponta a ponta, por baixo do teclado e das barras).
    Surface(Modifier.fillMaxSize(), color = Fundo, contentColor = MaterialTheme.colorScheme.onBackground) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            Text("PT2VHF Repetidoras", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Amarelo)
            Text(
                "Informe o seu indicativo de radioamador para usar o app.",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                "Só o indicativo é enviado ao site www.pt2vhf.com, para sabermos quem usa o app. " +
                    "A sua posição nunca sai do aparelho.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = texto,
                onValueChange = { texto = it.uppercase(); erro = false },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Indicativo") },
                placeholder = { Text("PY2XYZ") },
                isError = erro,
                supportingText = { if (erro) Text("Indicativo inválido") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { salvar() }),
            )
            Button(onClick = { salvar() }, modifier = Modifier.fillMaxWidth()) { Text("Continuar") }
            // Item 17: quem não é radioamador usa o app, mas sem aferir nem sugerir correções.
            if (onVisitante != null) {
                TextButton(onClick = onVisitante, modifier = Modifier.fillMaxWidth()) { Text("Não sou radioamador") }
                Text(
                    "Sem indicativo você consulta a lista e o mapa; aferir e sugerir correções é só para radioamadores.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (onCancelar != null) {
                TextButton(onClick = onCancelar, modifier = Modifier.fillMaxWidth()) { Text("Cancelar") }
            }
        }
    }
}
