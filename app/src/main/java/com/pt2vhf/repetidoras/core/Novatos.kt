package com.pt2vhf.repetidoras.core

import org.json.JSONObject

/** Item 63: indicativos novos na Anatel no mês corrente (novatos.php do site), acumulados a cada rodada. */
data class Novatos(
    /** AAAA-MM. */
    val mes: String,
    /** Data (AAAA-MM-DD) da última rodada que trouxe novatos. */
    val rodada: String,
    val indicativos: List<String>,
) {
    /** "dezembro de 2026". */
    val nomeMes: String
        get() {
            val m = mes.substringAfter('-', "").toIntOrNull()
            return MESES.getOrNull((m ?: 0) - 1)?.let { "$it de ${mes.substringBefore('-')}" } ?: mes
        }

    companion object {
        private val MESES = listOf(
            "janeiro", "fevereiro", "março", "abril", "maio", "junho",
            "julho", "agosto", "setembro", "outubro", "novembro", "dezembro",
        )

        /** null quando o mês ainda não tem novatos. */
        fun ler(o: JSONObject): Novatos? {
            val lista = o.optJSONArray("indicativos") ?: return null
            val rodada = if (o.isNull("rodada")) "" else o.optString("rodada")
            val indicativos = (0 until lista.length()).map { lista.optString(it) }.filter { it.isNotBlank() }
            return if (rodada.isBlank() || indicativos.isEmpty()) null else Novatos(o.optString("mes"), rodada, indicativos)
        }

        /** A tela aparece uma vez a cada rodada; [vista] é a rodada do último OK. */
        fun aMostrar(novatos: Novatos?, vista: String?): Novatos? = novatos?.takeIf { it.rodada != vista }
    }
}
