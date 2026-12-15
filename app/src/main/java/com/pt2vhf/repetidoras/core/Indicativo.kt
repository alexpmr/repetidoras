package com.pt2vhf.repetidoras.core

object Indicativo {
    /** Mesmo formato aceito pelo site (stations_lib.php): letras e dígitos, até dois "/" (ex.: CT/PY2XYZ/P). */
    private val FORMATO = Regex("^(?=.*[0-9])(?=.*[A-Z])[A-Z0-9]{1,8}(/[A-Z0-9]{1,8}){0,2}$")
    private val INVALIDOS = setOf("NOCALL", "N0CALL", "MYCALL", "CALLSIGN", "TEST", "PY0XXX")

    /** Normaliza (maiúsculas, sem SSID) e valida; null se não parecer um indicativo. */
    fun normalizar(bruto: String): String? {
        val call = bruto.trim().uppercase().replace(Regex("-[A-Z0-9]{1,2}$"), "")
        if (call.isEmpty() || call.length > 16 || !FORMATO.matches(call) || call in INVALIDOS) return null
        return call
    }
}
