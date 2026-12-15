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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
        val orientacao = FloatArray(3)
        val ouvinte = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(matriz, e.values)
                SensorManager.getOrientation(matriz, orientacao)
                @Suppress("DEPRECATION")
                val giro = when ((contexto.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.rotation) {
                    Surface.ROTATION_90 -> 90f
                    Surface.ROTATION_180 -> 180f
                    Surface.ROTATION_270 -> 270f
                    else -> 0f
                }
                val graus = ((Math.toDegrees(orientacao[0].toDouble()).toFloat() + declinacao + giro) % 360 + 360) % 360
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

/** Pequena seta que aponta para [angulo] graus (0 = para cima). */
@Composable
fun Seta(angulo: Float, modifier: Modifier = Modifier, tamanho: Dp = 18.dp, cor: Color = Amarelo) {
    Canvas(modifier.size(tamanho)) {
        rotate(angulo) {
            val w = size.width
            val h = size.height
            val p = Path().apply {
                moveTo(w / 2, 0f)
                lineTo(w * 0.85f, h)
                lineTo(w / 2, h * 0.72f)
                lineTo(w * 0.15f, h)
                close()
            }
            drawPath(p, cor)
        }
    }
}

/**
 * Bússola: a rosa gira com o aparelho (N sempre no norte) e a seta amarela aponta para a repetidora.
 * Sem bússola no aparelho, fica com o norte para cima.
 */
@Composable
fun Bussola(rumoAparelho: Float?, rumoAlvo: Float?, modifier: Modifier = Modifier, tamanho: Dp = 200.dp) {
    val giroRosa = -(rumoAparelho ?: 0f)
    Canvas(modifier.size(tamanho)) {
        val c = Offset(size.width / 2, size.height / 2)
        val r = size.minDimension / 2 * 0.92f
        drawCircle(Cartao, r, c)
        drawCircle(TextoFraco, r, c, style = Stroke(width = 2.dp.toPx()))
        rotate(giroRosa, c) {
            for (g in 0 until 360 step 30) {
                val a = Math.toRadians(g.toDouble() - 90)
                val ini = if (g % 90 == 0) r * 0.80f else r * 0.88f
                drawLine(
                    if (g == 0) Color(0xFFE5484D) else TextoFraco,
                    Offset(c.x + ini * cos(a).toFloat(), c.y + ini * sin(a).toFloat()),
                    Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat()),
                    strokeWidth = (if (g % 90 == 0) 3f else 1.5f).dp.toPx(),
                )
            }
            val texto = android.graphics.Paint().apply {
                isAntiAlias = true
                textAlign = android.graphics.Paint.Align.CENTER
                textSize = 16.dp.toPx()
                isFakeBoldText = true
            }
            listOf("N" to 0, "L" to 90, "S" to 180, "O" to 270).forEach { (letra, g) ->
                val a = Math.toRadians(g.toDouble() - 90)
                val d = r * 0.64f
                texto.color = if (letra == "N") 0xFFE5484D.toInt() else 0xFFE6EDF7.toInt()
                drawContext.canvas.nativeCanvas.drawText(
                    letra, c.x + d * cos(a).toFloat(), c.y + d * sin(a).toFloat() + texto.textSize / 3, texto,
                )
            }
            if (rumoAlvo != null) {
                rotate(rumoAlvo, c) {
                    val p = Path().apply {
                        moveTo(c.x, c.y - r * 0.78f)
                        lineTo(c.x + r * 0.16f, c.y + r * 0.10f)
                        lineTo(c.x, c.y - r * 0.05f)
                        lineTo(c.x - r * 0.16f, c.y + r * 0.10f)
                        close()
                    }
                    drawPath(p, Amarelo)
                }
            }
        }
        drawCircle(Color.White, 4.dp.toPx(), c)
    }
}
