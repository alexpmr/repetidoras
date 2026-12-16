package com.pt2vhf.repetidoras.ui

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pt2vhf.repetidoras.core.Geo
import com.pt2vhf.repetidoras.core.Posicao
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Direção do aparelho em graus em relação ao norte verdadeiro (0 = norte). Em movimento vale o rumo do
 * GPS ([rumoGps]); parado, o sensor de rotação (magnetômetro). Null se parado e sem bússola.
 */
@Composable
fun rememberRumoAparelho(posicao: Posicao?, rumoGps: Float?): State<Float?> {
    val magnetico = rememberRumoMagnetico(posicao)
    val gps = rememberUpdatedState(rumoGps)
    return remember { derivedStateOf { gps.value ?: magnetico.value } }
}

/** Rumo pelo sensor de rotação; atualiza só quando muda pelo menos 2°. */
@Composable
private fun rememberRumoMagnetico(posicao: Posicao?): State<Float?> {
    val contexto = LocalContext.current
    val rumo = remember { mutableStateOf<Float?>(null) }
    val declinacao = remember(posicao?.lat?.toInt(), posicao?.lon?.toInt()) {
        posicao?.let { GeomagneticField(it.lat.toFloat(), it.lon.toFloat(), 0f, System.currentTimeMillis()).declination } ?: 0f
    }
    DisposableEffect(contexto, declinacao) {
        val sm = contexto.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val matriz = FloatArray(9)
        val ouvinte = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(matriz, e.values)
                @Suppress("DEPRECATION")
                val giro = when ((contexto.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.rotation) {
                    Surface.ROTATION_90 -> 90
                    Surface.ROTATION_180 -> 180
                    Surface.ROTATION_270 -> 270
                    else -> 0
                }
                // Item 29: rumo para onde o usuário olha, sem virar 180° com o aparelho em pé.
                val magnetico = Geo.rumoTela(matriz, giro) ?: return
                val graus = ((magnetico.toFloat() + declinacao) % 360 + 360) % 360
                val antes = rumo.value
                if (antes == null || abs(((graus - antes + 540) % 360) - 180) >= 2f) rumo.value = graus
            }

            override fun onAccuracyChanged(s: Sensor?, precisao: Int) {}
        }
        if (sensor != null) sm.registerListener(ouvinte, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(ouvinte) }
    }
    return rumo
}

// Cores da bússola antiga (item 30).
private val Latao = Color(0xFFB8893A)
private val LataoEscuro = Color(0xFF6E4E1E)
private val LataoClaro = Color(0xFFE2C27A)
private val Pergaminho = Color(0xFFF1E4C3)
private val PergaminhoEscuro = Color(0xFFD9C595)
private val Tinta = Color(0xFF3B2A17)
private val Carmim = Color(0xFFA8231C)
private val AcoAzul = Color(0xFF2E3D52)

/**
 * Agulha clássica de bússola, em losango: metade carmim na ponta (para onde aponta) e metade azul-aço na cauda,
 * cada metade com um lado claro e um escuro para dar relevo. [comprimento] é a distância do centro até a ponta.
 */
private fun DrawScope.agulha(c: Offset, comprimento: Float, largura: Float) {
    val ponta = Offset(c.x, c.y - comprimento)
    val cauda = Offset(c.x, c.y + comprimento * 0.82f)
    val esq = Offset(c.x - largura, c.y)
    val dir = Offset(c.x + largura, c.y)
    fun tri(a: Offset, b: Offset, d: Offset) = Path().apply { moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(d.x, d.y); close() }
    // Sombra leve.
    val sombra = Offset(largura * 0.25f, largura * 0.35f)
    drawPath(Path().apply {
        moveTo(ponta.x + sombra.x, ponta.y + sombra.y); lineTo(dir.x + sombra.x, dir.y + sombra.y)
        lineTo(cauda.x + sombra.x, cauda.y + sombra.y); lineTo(esq.x + sombra.x, esq.y + sombra.y); close()
    }, Color(0x55000000))
    drawPath(tri(ponta, esq, c), Color(0xFFD1392F))
    drawPath(tri(ponta, dir, c), Carmim)
    drawPath(tri(cauda, esq, c), Color(0xFF4A5D78))
    drawPath(tri(cauda, dir, c), AcoAzul)
    val contorno = Path().apply { moveTo(ponta.x, ponta.y); lineTo(dir.x, dir.y); lineTo(cauda.x, cauda.y); lineTo(esq.x, esq.y); close() }
    drawPath(contorno, Tinta, style = Stroke(width = largura * 0.12f))
}

/** Pequena agulha de bússola que aponta para [angulo] graus (0 = para cima). */
@Composable
fun Seta(angulo: Float, modifier: Modifier = Modifier, tamanho: Dp = 20.dp, cor: Color = Amarelo) {
    Canvas(modifier.size(tamanho)) {
        val c = Offset(size.width / 2, size.height / 2)
        rotate(angulo, c) {
            agulha(c, size.minDimension * 0.48f, size.minDimension * 0.17f)
        }
        drawCircle(LataoClaro, size.minDimension * 0.07f, c)
    }
}

/**
 * Bússola antiga (item 30): aro de latão, mostrador de pergaminho com rosa dos ventos de 16 pontas, que gira com o
 * aparelho (N sempre no norte), e a agulha clássica apontando para a repetidora. Sem bússola no aparelho, fica com
 * o norte para cima.
 */
@Composable
fun Bussola(rumoAparelho: Float?, rumoAlvo: Float?, modifier: Modifier = Modifier, tamanho: Dp = 220.dp) {
    val giroRosa = -(rumoAparelho ?: 0f)
    Canvas(modifier.size(tamanho)) {
        val c = Offset(size.width / 2, size.height / 2)
        val r = size.minDimension / 2 * 0.96f
        // Aro de latão.
        drawCircle(Brush.radialGradient(listOf(LataoClaro, Latao, LataoEscuro), c, r), r, c)
        drawCircle(LataoEscuro, r, c, style = Stroke(width = 1.5.dp.toPx()))
        val rm = r * 0.86f
        // Mostrador de pergaminho.
        drawCircle(Brush.radialGradient(listOf(Pergaminho, Pergaminho, PergaminhoEscuro), c, rm), rm, c)
        drawCircle(LataoEscuro, rm, c, style = Stroke(width = 1.dp.toPx()))
        rotate(giroRosa, c) {
            // Graduação: traço a cada 5°, maior a cada 15°.
            for (g in 0 until 360 step 5) {
                val a = Math.toRadians(g.toDouble() - 90)
                val ini = if (g % 15 == 0) rm * 0.86f else rm * 0.92f
                drawLine(
                    Tinta,
                    Offset(c.x + ini * cos(a).toFloat(), c.y + ini * sin(a).toFloat()),
                    Offset(c.x + rm * 0.98f * cos(a).toFloat(), c.y + rm * 0.98f * sin(a).toFloat()),
                    strokeWidth = (if (g % 15 == 0) 1.4f else 0.8f).dp.toPx(),
                )
            }
            drawCircle(Tinta, rm * 0.84f, c, style = Stroke(width = 0.8.dp.toPx()))
            // Rosa dos ventos: 16 pontas (cardeais maiores, colaterais médias, subcolaterais pequenas).
            for (k in 0 until 16) {
                val g = k * 22.5f
                val (comp, larg) = when {
                    k % 4 == 0 -> rm * 0.74f to rm * 0.11f
                    k % 2 == 0 -> rm * 0.52f to rm * 0.08f
                    else -> rm * 0.36f to rm * 0.05f
                }
                rotate(g, c) {
                    val ponta = Offset(c.x, c.y - comp)
                    val esq = Path().apply { moveTo(ponta.x, ponta.y); lineTo(c.x - larg, c.y - larg); lineTo(c.x, c.y); close() }
                    val dir = Path().apply { moveTo(ponta.x, ponta.y); lineTo(c.x + larg, c.y - larg); lineTo(c.x, c.y); close() }
                    drawPath(esq, if (k % 4 == 0) Tinta else PergaminhoEscuro)
                    drawPath(dir, if (k % 4 == 0) LataoEscuro else Pergaminho)
                    drawPath(Path().apply {
                        moveTo(ponta.x, ponta.y); lineTo(c.x + larg, c.y - larg); lineTo(c.x, c.y); lineTo(c.x - larg, c.y - larg); close()
                    }, Tinta, style = Stroke(width = 0.6.dp.toPx()))
                }
            }
            drawCircle(Tinta, rm * 0.18f, c, style = Stroke(width = 0.8.dp.toPx()))
            // Letras dos pontos cardeais, em serifa, sobre o aro interno.
            val texto = android.graphics.Paint().apply {
                isAntiAlias = true
                textAlign = android.graphics.Paint.Align.CENTER
                textSize = rm * 0.15f
                typeface = android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD)
            }
            listOf("N" to 0, "L" to 90, "S" to 180, "O" to 270).forEach { (letra, g) ->
                val a = Math.toRadians(g.toDouble() - 90)
                val d = rm * 0.80f
                val x = c.x + d * cos(a).toFloat()
                val y = c.y + d * sin(a).toFloat()
                // Fundo de pergaminho para a letra ficar legível sobre os traços.
                drawCircle(Pergaminho, texto.textSize * 0.62f, Offset(x, y))
                texto.color = if (letra == "N") Carmim.toArgb() else Tinta.toArgb()
                drawContext.canvas.nativeCanvas.save()
                drawContext.canvas.nativeCanvas.rotate(g.toFloat(), x, y)
                drawContext.canvas.nativeCanvas.drawText(letra, x, y + texto.textSize / 3, texto)
                drawContext.canvas.nativeCanvas.restore()
            }
            if (rumoAlvo != null) {
                rotate(rumoAlvo, c) { agulha(c, rm * 0.80f, rm * 0.13f) }
            }
        }
        // Pino central de latão.
        drawCircle(LataoEscuro, rm * 0.075f, c)
        drawCircle(Brush.radialGradient(listOf(LataoClaro, Latao), Offset(c.x - rm * 0.02f, c.y - rm * 0.02f), rm * 0.06f), rm * 0.055f, c)
        // Marca fixa no topo do aro: a frente do aparelho.
        drawPath(Path().apply {
            moveTo(c.x, c.y - rm - r * 0.01f); lineTo(c.x - r * 0.05f, c.y - r * 0.995f); lineTo(c.x + r * 0.05f, c.y - r * 0.995f); close()
        }, Tinta)
    }
}
