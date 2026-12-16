package com.pt2vhf.repetidoras.core

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object Geo {
    private const val RAIO_TERRA_KM = 6371.0088

    fun distanciaKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * RAIO_TERRA_KM * atan2(sqrt(a), sqrt(1 - a))
    }

    /** Rumo inicial de 1 para 2, em graus (0 = norte, 90 = leste). */
    fun rumoGraus(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val f1 = Math.toRadians(lat1)
        val f2 = Math.toRadians(lat2)
        val dl = Math.toRadians(lon2 - lon1)
        val y = sin(dl) * cos(f2)
        val x = cos(f1) * sin(f2) - sin(f1) * cos(f2) * cos(dl)
        return (Math.toDegrees(atan2(y, x)) + 360) % 360
    }

    private val PONTOS = listOf("N", "NE", "L", "SE", "S", "SO", "O", "NO")

    /** Ponto cardeal em português (L = leste, O = oeste). */
    fun pontoCardeal(graus: Double): String = PONTOS[((graus / 45).roundToInt()) % 8]

    /** Locator Maidenhead de 6 caracteres (ex.: GH64ip). */
    fun locator(lat: Double, lon: Double): String {
        val lo = lon + 180
        val la = lat + 90
        val a = 'A'.code
        val sb = StringBuilder()
        sb.append((a + floor(lo / 20).toInt()).toChar())
        sb.append((a + floor(la / 10).toInt()).toChar())
        sb.append(floor((lo % 20) / 2).toInt())
        sb.append(floor(la % 10).toInt())
        sb.append(('a'.code + floor((lo % 2) * 12).toInt()).toChar())
        sb.append(('a'.code + floor((la % 1) * 24).toInt()).toChar())
        return sb.toString()
    }

    /** Centro do quadrado de um grid locator de 4 ou 6 caracteres (ex.: GH64be); null se inválido. */
    fun deLocator(loc: String): Posicao? {
        val g = loc.trim().uppercase()
        if (!Regex("^[A-R]{2}[0-9]{2}([A-X]{2})?$").matches(g)) return null
        var lon = (g[0] - 'A') * 20.0 + (g[2] - '0') * 2.0 - 180
        var lat = (g[1] - 'A') * 10.0 + (g[3] - '0') * 1.0 - 90
        if (g.length == 6) {
            lon += (g[4] - 'A') * (2.0 / 24) + 1.0 / 24
            lat += (g[5] - 'A') * (1.0 / 24) + 0.5 / 24
        } else {
            lon += 1.0
            lat += 0.5
        }
        return Posicao(lat, lon)
    }

    fun formatarDistancia(km: Double): String =
        if (km < 10) String.format(java.util.Locale("pt", "BR"), "%.1f km", km) else "${km.roundToInt()} km"

    /** Acima disso (≈ 5 km/h) o rumo do GPS vale como direção; abaixo, considera parado. */
    const val VELOCIDADE_MIN_MS = 1.4

    /**
     * Rumo do deslocamento pelo GPS, quando em movimento e com leitura recente (até 10 s); senão null,
     * e a direção passa para o magnetômetro.
     */
    fun rumoGps(temRumo: Boolean, rumo: Float, velocidadeMs: Float?, idadeMs: Long): Float? =
        if (temRumo && velocidadeMs != null && velocidadeMs >= VELOCIDADE_MIN_MS && idadeMs in 0..10_000) rumo else null

    /**
     * Rumo (0–360, norte = 0) para onde o usuário olha, a partir da matriz de rotação do aparelho (3×3, linha a
     * linha, do aparelho para o mundo leste/norte/cima, como a do SensorManager) e do giro da tela em graus.
     *
     * O getOrientation usa só o "topo" da tela projetado no chão: com o aparelho em pé e o topo inclinado para
     * trás (suporte de carro, celular erguido), essa projeção aponta para as costas do usuário e o rumo vira 180°
     * (item 29). Aqui soma o topo da tela com o verso do aparelho (para onde a câmera traseira aponta): deitado
     * vale o topo, em pé vale o verso, e os dois sempre apontam para a frente de quem olha a tela.
     * Null quando não dá para saber (aparelho de tela para baixo, por exemplo).
     */
    fun rumoTela(m: FloatArray, giroTela: Int): Double? {
        // Topo da tela em coordenadas do aparelho, conforme o giro da tela.
        val (ux, uy) = when (((giroTela % 360) + 360) % 360) {
            90 -> 1f to 0f
            180 -> 0f to -1f
            270 -> -1f to 0f
            else -> 0f to 1f
        }
        val leste = m[0] * ux + m[1] * uy - m[2]
        val norte = m[3] * ux + m[4] * uy - m[5]
        if (kotlin.math.hypot(leste.toDouble(), norte.toDouble()) < 0.2) return null
        return (Math.toDegrees(atan2(leste.toDouble(), norte.toDouble())) + 360) % 360
    }
}

/** Ângulo (0–360) para desenhar uma seta que aponta de [rumoAparelho] para [rumoAlvo]; norte se não há bússola. */
fun anguloSeta(rumoAlvo: Double, rumoAparelho: Double?): Double = ((rumoAlvo - (rumoAparelho ?: 0.0)) % 360 + 360) % 360
