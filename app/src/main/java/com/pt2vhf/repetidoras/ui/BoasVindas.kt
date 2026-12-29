package com.pt2vhf.repetidoras.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pt2vhf.repetidoras.core.Novatos

/** Item 63: boas-vindas aos novos radioamadores do mês, depois da abertura. Fecha no OK. */
@Composable
fun TelaNovatos(novatos: Novatos, onOk: () -> Unit) {
    val n = novatos.indicativos.size
    Column(
        Modifier.fillMaxSize().background(Fundo).safeDrawingPadding().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "Bem-vindo aos novos radioamadores do mês!",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = Amarelo,
            textAlign = TextAlign.Center,
        )
        Text(
            (if (n == 1) "1 novo indicativo" else "$n novos indicativos") + " em ${novatos.nomeMes}",
            color = TextoFraco,
            textAlign = TextAlign.Center,
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(96.dp),
            modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(novatos.indicativos) {
                Text(
                    it,
                    Modifier.background(Cartao, RoundedCornerShape(8.dp)).padding(vertical = 8.dp),
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
        Button(onClick = onOk, modifier = Modifier.fillMaxWidth()) { Text("OK") }
    }
}
