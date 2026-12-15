package com.pt2vhf.repetidoras.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Fundo = Color(0xFF0B131C)
val Barra = Color(0xFF111C28)
val Cartao = Color(0xFF16222F)
val Amarelo = Color(0xFFF5C400)
val Azul = Color(0xFF2F86D6)
val TextoFraco = Color(0xFF9AA8B8)
val Verde = Color(0xFF3FB950)
val Vermelho = Color(0xFFE5484D)

@Composable
fun TemaPt2vhf(conteudo: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Amarelo,
            onPrimary = Color(0xFF1A1400),
            secondary = Azul,
            background = Fundo,
            surface = Barra,
            surfaceVariant = Cartao,
            surfaceContainer = Barra,
            surfaceContainerHigh = Cartao,
            onSurfaceVariant = TextoFraco,
        ),
        content = conteudo,
    )
}
