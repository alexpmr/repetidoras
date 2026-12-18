package com.pt2vhf.repetidoras.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pt2vhf.repetidoras.data.Registro
import com.pt2vhf.repetidoras.core.Confiabilidade
import com.pt2vhf.repetidoras.core.Geo
import com.pt2vhf.repetidoras.core.formatarData
import com.pt2vhf.repetidoras.core.Posicao
import com.pt2vhf.repetidoras.core.Repetidora
import com.pt2vhf.repetidoras.core.formatarMhz
import com.pt2vhf.repetidoras.core.formatarShift
import com.pt2vhf.repetidoras.core.formatarTom
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaDetalhe(
    r: Repetidora,
    posicao: Posicao?,
    rumoGps: Float?,
    visitante: Boolean,
    favorita: Boolean,
    onFavorita: () -> Unit,
    onAtualizada: (Repetidora) -> Unit,
    onVerNoMapa: () -> Unit,
    onIncluir: () -> Unit,
    onVoltar: () -> Unit,
) {
    val rumoAparelho by rememberRumoAparelho(posicao, rumoGps)
    val contexto = LocalContext.current
    val area = LocalClipboardManager.current
    var fichaResp by remember { mutableStateOf<String?>(null) }
    fichaResp?.let { DialogoConsulta(it) { fichaResp = null } }
    val resumo = "${r.indicativo} ${r.cidade}-${r.uf}: escuta ${formatarMhz(r.escuta)} MHz, " +
        "transmite ${formatarMhz(r.transmite)} MHz (${formatarShift(r.shift)})" +
        (r.tomHz?.let { ", tom ${formatarTom(it)}" } ?: "") + ". PT2VHF Repetidoras – www.pt2vhf.com/repetidoras"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(r.indicativo, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onVoltar) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") }
                },
                actions = {
                    IconButton(onClick = onFavorita) {
                        Icon(
                            if (favorita) Icons.Filled.Star else Icons.Outlined.Star,
                            if (favorita) "Tirar das favoritas" else "Marcar como favorita",
                            tint = if (favorita) Amarelo else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    IconButton(onClick = {
                        val envio = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, resumo)
                        contexto.startActivity(Intent.createChooser(envio, "Compartilhar repetidora"))
                    }) { Icon(Icons.Filled.Share, "Compartilhar") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Barra),
            )
        },
        containerColor = Fundo,
    ) { margens ->
        Column(
            Modifier.padding(margens).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val agora = remember(r) { java.time.Instant.now() }
            val confianca = remember(r) { Confiabilidade.calcular(r, agora) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${r.cidade} – ${r.uf}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                SinalSelo(confianca.selo, comTexto = true)
            }
            // Item 32: estrelas (aferições e licença).
            Estrelinhas(remember(r) { com.pt2vhf.repetidoras.core.Estrelas.de(r, agora) }, grande = true)
            // Selo de confiança (item 20) e licença (item 18).
            Text(
                Confiabilidade.descrever(confianca, r, agora),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (Confiabilidade.nova(r, java.time.LocalDate.now())) {
                Text("Nova: licenciada em ${formatarData(r.licenciadaEm ?: "")}", style = MaterialTheme.typography.bodySmall, color = Amarelo)
            }

            Card(colors = CardDefaults.cardColors(containerColor = Cartao)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Escuta (saída da repetidora)", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    // Item 49: shift à direita da escuta, na mesma fonte e cor (fica entre as duas frequências).
                    // Item 52: o shift em fonte menor, para não passar da largura ("+600 kHz").
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            "${formatarMhz(r.escuta)} MHz",
                            style = MaterialTheme.typography.headlineMedium,
                            fontFamily = FontFamily.Monospace,
                            color = Amarelo,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            " " + formatarShift(r.shift),
                            Modifier.padding(bottom = 4.dp),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = FontFamily.Monospace,
                            color = Amarelo,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text("Transmite (entrada)", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "${formatarMhz(r.transmite)} MHz",
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = FontFamily.Monospace,
                    )
                    Text(
                        "Tom: " + (r.tomHz?.let { formatarTom(it) } ?: "Não") +
                            "  ·  Modo " + (r.modo ?: "FM") + "  ·  Banda ${r.banda.nome}",
                        Modifier.padding(top = 4.dp),
                    )
                    // Item 35: RPT1/RPT2 para programar o rádio D-STAR (calculados pelo indicativo se a base não tiver).
                    if (r.modo == "D-STAR" || r.rpt1 != null) {
                        val rpt1 = r.rpt1 ?: com.pt2vhf.repetidoras.core.Dstar.rpt1(r.indicativo)
                        val rpt2 = r.rpt2 ?: com.pt2vhf.repetidoras.core.Dstar.rpt2(r.indicativo)
                        if (rpt1 != null && rpt2 != null) {
                            Text(
                                "RPT1 \"$rpt1\"  ·  RPT2 \"$rpt2\"" + if (r.rpt1 == null) " (padrão)" else "",
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }
                    if (r.hotspot) Text("Hotspot de pequeno alcance", color = Amarelo)
                }
            }

            // Item 36: contato do responsável, com toque para ligar ou mandar e-mail.
            if (r.responsavel != null || r.fistel != null || r.contato != null || r.contatoObs != null) {
                Card(colors = CardDefaults.cardColors(containerColor = Cartao)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Responsável", fontWeight = FontWeight.Bold)
                        // Item 47: indicativo do responsável; toque abre a consulta do radioamador.
                        r.responsavel?.let { nome ->
                            val ind = com.pt2vhf.repetidoras.core.Responsavel.indicativo(nome)
                            if (ind != null) TextButton(onClick = { fichaResp = ind }) { Text(ind, fontFamily = FontFamily.Monospace) }
                            else Text(nome, style = MaterialTheme.typography.bodyLarge)
                        }
                        // Item 55: número Fistel da Anatel.
                        r.fistel?.let { Text("Fistel: $it", fontFamily = FontFamily.Monospace, color = TextoFraco) }
                        r.contato?.let { c ->
                            val email = com.pt2vhf.repetidoras.core.Contato.eEmail(c)
                            val tel = com.pt2vhf.repetidoras.core.Contato.telefone(c)
                            TextButton(onClick = {
                                val uri = if (email) "mailto:$c" else "tel:${tel ?: c}"
                                runCatching { contexto.startActivity(android.content.Intent(if (email) android.content.Intent.ACTION_SENDTO else android.content.Intent.ACTION_DIAL, android.net.Uri.parse(uri))) }
                            }) { Text(c) }
                        }
                        r.contatoObs?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Cartao)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val rumo = posicao?.let { Geo.rumoGraus(it.lat, it.lon, r.lat, r.lon) }
                    Bussola(rumoAparelho, rumo?.toFloat())
                    // Item 42: distância grande abaixo da bússola, como no Sonde Finder.
                    posicao?.let {
                        val dist = Geo.formatarDistancia(Geo.distanciaKm(it.lat, it.lon, r.lat, r.lon))
                        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.Bottom) {
                            Text(
                                dist.substringBeforeLast(' '),
                                fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 42.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                " " + dist.substringAfterLast(' '),
                                Modifier.padding(bottom = 7.dp),
                                fontFamily = FontFamily.Monospace, fontSize = 18.sp, color = TextoFraco,
                            )
                        }
                    }
                    // Item 49: endereço do OSM abaixo da distância e, abaixo dele, a cidade do registro.
                    r.endereco?.let {
                        Text(it, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                        Text("© OpenStreetMap", style = MaterialTheme.typography.labelSmall, color = TextoFraco)
                    }
                    Text("${r.cidade} – ${r.uf}", Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodyMedium, color = TextoFraco)
                    if (rumo == null) {
                        Text("Ative a localização para ver a direção e a distância.", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall, color = TextoFraco)
                    }
                }
            }

            // Cada aferição ou correção recarrega o histórico.
            var recarregar by remember { mutableIntStateOf(0) }
            val eu = remember { Registro(contexto).indicativo }
            if (visitante) {
                // Item 17: aferir e sugerir correções é só para radioamadores.
                Card(colors = CardDefaults.cardColors(containerColor = Cartao)) {
                    Text(
                        "Aferir e sugerir correções é exclusivo para radioamadores. Para isso, toque em \"Visitante\" no topo da lista e informe o seu indicativo.",
                        Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoFraco,
                    )
                }
            } else if (r.incluidaPor != null && r.incluidaPor == eu) {
                // Item 25: quem incluiu não afere (contraprova).
                Card(colors = CardDefaults.cardColors(containerColor = Cartao)) {
                    Text(
                        "Você incluiu esta repetidora. A aferição fica com outros colegas, para servir de contraprova.",
                        Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoFraco,
                    )
                }
                CartaoCorrecao(r, onAtualizada) { recarregar++ }
            } else {
                CartaoFuncionamento(r) { onAtualizada(it); recarregar++ }
                CartaoCorrecao(r, onAtualizada) { recarregar++ }
            }
            CartaoHistorico(r, recarregar, visitante, onAtualizada)

            Card(colors = CardDefaults.cardColors(containerColor = Cartao)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (posicao != null) {
                        val km = Geo.distanciaKm(posicao.lat, posicao.lon, r.lat, r.lon)
                        val rumo = Geo.rumoGraus(posicao.lat, posicao.lon, r.lat, r.lon)
                        Linha("Distância", "${Geo.formatarDistancia(km)} · ${rumo.roundToInt()}° ${Geo.pontoCardeal(rumo)}")
                        HorizontalDivider()
                    }
                    r.obs?.let { Linha("Observação", it) }
                    Linha("Indicativo da estação", r.indicativo)
                    Linha("Ligação via satélite", if (r.satelite) "Sim" else "Não")
                    r.potenciaW?.let { Linha("Potência", "${it.roundToInt()} W") }
                    r.alturaM?.let { Linha("Altura da antena", "${it.roundToInt()} m") }
                    r.altitudeM?.let { Linha("Altitude do local", "${it.roundToInt()} m") }
                    Linha("Coordenadas", String.format(Locale.ROOT, "%.5f, %.5f", r.lat, r.lon))
                    Linha("Locator", Geo.locator(r.lat, r.lon))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    area.setText(AnnotatedString(formatarMhz(r.escuta)))
                    Toast.makeText(contexto, "Frequência copiada", Toast.LENGTH_SHORT).show()
                }) { Text("Copiar frequência") }
                // Item 10 do backlog: abre o mapa do próprio app, centrado na repetidora.
                OutlinedButton(onClick = onVerNoMapa) { Text("Ver no mapa") }
            }
            if (!visitante) {
                // Item 25: outra repetidora no mesmo local, já com cidade, UF e posição preenchidas.
                TextButton(onClick = onIncluir) { Text("Há outra repetidora neste local? Incluir") }
            }

            r.fonte?.let {
                Text(
                    "Fonte complementar: $it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Linha(rotulo: String, valor: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(rotulo, Modifier.padding(end = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, Modifier.weight(1f), fontWeight = FontWeight.Medium, textAlign = TextAlign.End)
    }
}
