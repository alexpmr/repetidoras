package com.pt2vhf.repetidoras.core

import org.json.JSONObject
import kotlin.math.abs

/**
 * Uma repetidora da base. As frequências vêm do ponto de vista da estação (como na Anatel):
 * o radioamador escuta em [txEstacao] e transmite em [rxEstacao].
 */
data class Repetidora(
    val id: String,
    val indicativo: String,
    val rxEstacao: Double,
    val txEstacao: Double,
    val satelite: Boolean,
    val potenciaW: Double?,
    val alturaM: Double?,
    val altitudeM: Double?,
    val lat: Double,
    val lon: Double,
    val cidade: String,
    val uf: String,
    /** Tom CTCSS de acesso, em Hz, quando conhecido. */
    val tomHz: Double? = null,
    /** Modo (FM, DMR…), quando conhecido. */
    val modo: String? = null,
    /** De onde veio o complemento (tom, modo ou a própria repetidora), quando não é só da planilha da Anatel. */
    val fonte: String? = null,
) {
    /** Chave única: o mesmo indicativo pode ter mais de uma estação ou frequência. */
    val chave: String get() = "$id|$txEstacao|$rxEstacao"

    /** Frequência que o radioamador escuta (saída da repetidora). */
    val escuta: Double get() = txEstacao

    /** Frequência que o radioamador transmite (entrada da repetidora). */
    val transmite: Double get() = rxEstacao

    /** Deslocamento para programar o rádio: transmite − escuta, em MHz. */
    val shift: Double get() = transmite - escuta

    val banda: Banda get() = Banda.de(escuta)
}

enum class Banda(val nome: String, val minMhz: Double, val maxMhz: Double) {
    M10("10 m", 28.0, 29.7),
    M6("6 m", 50.0, 54.0),
    M2("2 m", 144.0, 148.0),
    M125("1,25 m", 219.0, 225.0),
    CM70("70 cm", 420.0, 450.0),
    CM33("33 cm", 902.0, 928.0),
    CM23("23 cm", 1240.0, 1300.0),
    OUTRA("Outra", 0.0, 0.0);

    companion object {
        fun de(mhz: Double): Banda =
            entries.firstOrNull { it != OUTRA && mhz >= it.minMhz && mhz <= it.maxMhz } ?: OUTRA
    }
}

fun formatarMhz(mhz: Double): String = String.format(java.util.Locale.ROOT, "%.4f", mhz).let {
    // 147.3600 -> 147.360; 434.0250 -> 434.025; mantém ao menos 3 casas
    if (it.endsWith("0")) it.dropLast(1) else it
}

fun formatarShift(mhz: Double): String {
    if (abs(mhz) < 0.0005) return "simplex"
    val sinal = if (mhz > 0) "+" else "−"
    val v = abs(mhz)
    return if (v < 1.0) "$sinal${Math.round(v * 1000)} kHz"
    else sinal + String.format(java.util.Locale.ROOT, "%.3f", v).trimEnd('0').trimEnd('.') + " MHz"
}

fun formatarTom(hz: Double): String = String.format(java.util.Locale("pt", "BR"), "%.1f Hz", hz)

object BaseRepetidoras {
    fun ler(json: String): List<Repetidora> {
        val lista = JSONObject(json).getJSONArray("repetidoras")
        return (0 until lista.length()).map { i ->
            val o = lista.getJSONObject(i)
            fun num(n: String): Double? = if (o.isNull(n) || !o.has(n)) null else o.getDouble(n)
            Repetidora(
                id = o.getString("id"),
                indicativo = o.getString("indicativo"),
                rxEstacao = o.getDouble("rx"),
                txEstacao = o.getDouble("tx"),
                satelite = o.optBoolean("satelite", false),
                potenciaW = num("potencia"),
                alturaM = num("altura"),
                altitudeM = num("altitude"),
                lat = o.getDouble("lat"),
                lon = o.getDouble("lon"),
                cidade = o.optString("cidade"),
                uf = o.optString("uf"),
                tomHz = num("tom"),
                modo = if (o.isNull("modo")) null else o.optString("modo").ifBlank { null },
                fonte = if (o.isNull("fonte")) null else o.optString("fonte").ifBlank { null },
            )
        }
    }
}
