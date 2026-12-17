package com.pt2vhf.repetidoras.ui

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import android.view.WindowManager
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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

// Item 42: cores da bússola do PT2VHF Sonde Finder.
private val Face = Color(0xFF121A21)
private val Aro = Color(0xFF0F161C)
private val AroLinha = Color(0xFF26323C)
private val TracoMaior = Color(0xFFC5CED6)
private val TracoMenor = Color(0xFF3E4C57)
private val Cardeal = Color(0xFFE8EDF1)
private val Norte = Color(0xFFFF5C5C)
private val Numero = Color(0xFF7F8E9B)
private val Proa = Color(0xFF4DA3FF)
val Laranja = Color(0xFFFF8A3D)
private val Contorno = Color(0xFF0E1419)

/** Ângulo que gira pelo caminho mais curto e com suavização (não dá a volta de 359° para 0°). */
@Composable
private fun rememberAnguloSuave(alvo: Float): Float {
    val acumulado = remember { mutableFloatStateOf(alvo) }
    val atual = acumulado.floatValue
    val delta = ((alvo - atual) % 360 + 540) % 360 - 180
    if (abs(delta) > 0.01f) acumulado.floatValue = atual + delta
    val animado by animateFloatAsState(acumulado.floatValue, spring(stiffness = Spring.StiffnessLow), label = "angulo")
    return animado
}

/**
 * Agulha de ADF do Sonde Finder, em pé (aponta para cima). Cabeça grossa na cor de destaque com ponta de flecha;
 * cauda fina e cinza com penas, para nunca confundir a ponta com a cauda. [r] é o raio do mostrador.
 */
private fun DrawScope.agulhaAdf(c: Offset, r: Float, cor: Color) {
    val k = r / 150f
    val ponta = c.y - 134 * k
    val cauda = c.y + 118 * k
    val haste = Path().apply { addRect(androidx.compose.ui.geometry.Rect(c.x - 3.5f * k, ponta + 40 * k, c.x + 3.5f * k, c.y)) }
    val cabeca = Path().apply {
        moveTo(c.x, ponta); lineTo(c.x + 22 * k, ponta + 52 * k); lineTo(c.x, ponta + 42 * k)
        lineTo(c.x - 22 * k, ponta + 52 * k); close()
    }
    val sombra = Offset(0f, 2 * k)
    for (p in listOf(haste, cabeca)) {
        drawPath(p.also { it.translate(sombra) }, Color(0x8C000000))
        p.translate(-sombra)
    }
    for (p in listOf(haste, cabeca)) {
        drawPath(p, cor)
        drawPath(p, Contorno, style = Stroke(width = 1.5f * k * 1.6f, join = StrokeJoin.Round))
    }
    val larg = 3 * k
    drawLine(Numero, c, Offset(c.x, cauda), strokeWidth = larg, cap = StrokeCap.Round)
    for (i in 0..2) {
        val y = cauda - i * 10 * k
        drawLine(Numero, Offset(c.x, y - 12 * k), Offset(c.x - 11 * k, y), strokeWidth = larg, cap = StrokeCap.Round)
        drawLine(Numero, Offset(c.x, y - 12 * k), Offset(c.x + 11 * k, y), strokeWidth = larg, cap = StrokeCap.Round)
    }
}

/** Pequena agulha (a mesma da bússola) que aponta para [angulo] graus (0 = para cima). */
@Composable
fun Seta(angulo: Float, modifier: Modifier = Modifier, tamanho: Dp = 20.dp, cor: Color = Laranja) {
    val giro = rememberAnguloSuave(angulo)
    Canvas(modifier.size(tamanho)) {
        val c = Offset(size.width / 2, size.height / 2)
        rotate(giro, c) { agulhaAdf(c, size.minDimension / 2 * 1.1f, cor) }
        drawCircle(Contorno, size.minDimension * 0.09f, c)
        drawCircle(Cardeal, size.minDimension * 0.09f, c, style = Stroke(width = size.minDimension * 0.04f))
    }
}

/**
 * Item 42: bússola no modelo do PT2VHF Sonde Finder. Marca azul fixa no topo (frente do aparelho), mostrador escuro
 * com graduação a cada 5° que gira com o aparelho (N vermelho sempre no norte) e a agulha laranja de ADF apontando
 * para a repetidora. Sem bússola no aparelho, fica com o norte para cima.
 */
@Composable
fun Bussola(rumoAparelho: Float?, rumoAlvo: Float?, modifier: Modifier = Modifier, tamanho: Dp = 240.dp) {
    val giroCartao = rememberAnguloSuave(-(rumoAparelho ?: 0f))
    val giroAgulha = rememberAnguloSuave((rumoAlvo ?: 0f) - (rumoAparelho ?: 0f))
    Canvas(modifier.size(tamanho, tamanho + 18.dp)) {
        val d = density
        val cx = size.width / 2
        val lado = minOf(size.width, size.height - 18 * d)
        val r = lado / 2 - 4 * d
        val c = Offset(cx, 18 * d + lado / 2)
        // Marca da proa (direção do aparelho).
        drawPath(Path().apply { moveTo(cx - 10 * d, 0f); lineTo(cx + 10 * d, 0f); lineTo(cx, 14 * d); close() }, Proa)
        // Mostrador.
        drawCircle(Face, r, c)
        drawCircle(Aro, r - 5 * d, c, style = Stroke(width = 10 * d))
        drawCircle(AroLinha, r, c, style = Stroke(width = 1 * d))
        rotate(giroCartao, c) {
            for (i in 0 until 72) {
                val maior = i % 6 == 0
                rotate(i * 5f, c) {
                    val topo = c.y - r + 8 * d
                    drawLine(
                        if (maior) TracoMaior else TracoMenor,
                        Offset(cx, topo), Offset(cx, topo + (if (maior) 14 else 8) * d),
                        strokeWidth = (if (maior) 3 else 2) * d, cap = StrokeCap.Round,
                    )
                }
            }
            val pCardeal = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = android.graphics.Paint.Align.CENTER
                typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                textSize = r * 0.15f
            }
            val pNumero = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = android.graphics.Paint.Align.CENTER
                typeface = android.graphics.Typeface.MONOSPACE
                color = Numero.toArgb()
                textSize = r * 0.075f
            }
            val tela = drawContext.canvas.nativeCanvas
            for (i in 0 until 12) {
                val g = i * 30
                tela.save()
                tela.rotate(g.toFloat(), c.x, c.y)
                val letra = when (g) { 0 -> "N"; 90 -> "L"; 180 -> "S"; 270 -> "O"; else -> null }
                if (letra != null) {
                    pCardeal.color = (if (g == 0) Norte else Cardeal).toArgb()
                    tela.drawText(letra, cx, c.y - r + 30 * d + pCardeal.textSize * 0.8f, pCardeal)
                } else {
                    tela.drawText(g.toString(), cx, c.y - r + 30 * d + pNumero.textSize, pNumero)
                }
                tela.restore()
            }
        }
        if (rumoAlvo != null) rotate(giroAgulha, c) { agulhaAdf(c, r, Laranja) }
        // Pino central.
        drawCircle(Contorno, 12 * d, c)
        drawCircle(Cardeal, 12 * d, c, style = Stroke(width = 3 * d))
    }
}
