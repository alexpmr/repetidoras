package com.pt2vhf.repetidoras.core

import org.json.JSONObject

/** Dados digitados para incluir uma repetidora nova (item 25), na visão do radioamador. */
data class NovaRepetidora(
    val indicativo: String,
    val escuta: String,
    val transmite: String,
    val tom: String = "",
    val modo: String? = "FM",
    val cidade: String = "",
    val uf: String = "",
    /** "lat, lon" ou grid locator (ex.: GH64be). */
    val posicao: String = "",
    val satelite: Boolean = false,
    val potencia: String = "",
    val altura: String = "",
    val obs: String = "",
    val comentario: String = "",
    /** Item 37: "repetidora" ou "hotspot". */
    val tipo: String = "repetidora",
    /** Item 35 (D-STAR): RPT1 e RPT2; vazios = calcula pelo indicativo (módulo B e G). */
    val rpt1: String = "",
    val rpt2: String = "",
    /** Item 36. */
    val contato: String = "",
    val contatoObs: String = "",
    /** Item 47: indicativo do responsável, opcional. */
    val responsavel: String = "",
)

object Inclusao {
    val UFS = listOf(
        "AC", "AL", "AM", "AP", "BA", "CE", "DF", "ES", "GO", "MA", "MG", "MS", "MT", "PA", "PB", "PE", "PI", "PR",
        "RJ", "RN", "RO", "RR", "RS", "SC", "SE", "SP", "TO",
    )

    private fun num(s: String): Double? = s.trim().replace(',', '.').toDoubleOrNull()

    /** "−15,79, −47,88", "-15.79 -47.88" ou um grid locator. */
    fun lerPosicao(s: String): Posicao? {
        val t = s.trim()
        Geo.deLocator(t)?.let { return it }
        // Separa por ";", espaço ou vírgula seguida de espaço (a vírgula decimal fica).
        val partes = t.replace('−', '-').split(Regex("\\s*;\\s*|\\s+|,\\s+")).filter { it.isNotBlank() }
        if (partes.size != 2) return null
        val lat = num(partes[0]) ?: return null
        val lon = num(partes[1]) ?: return null
        return if (lat in -34.0..6.0 && lon in -75.0..-28.0) Posicao(lat, lon) else null
    }

    /**
     * Confere os dados e monta o corpo do incluir.php. Na base, rx/tx são da estação: a repetidora transmite (tx) na
     * frequência que o radioamador escuta. Lança IllegalArgumentException com a mensagem para o usuário.
     */
    fun corpo(n: NovaRepetidora): JSONObject {
        val ind = Indicativo.normalizar(n.indicativo)
        require(ind != null) { "Indicativo da repetidora inválido." }
        val escuta = num(n.escuta)
        require(escuta != null && Banda.de(escuta) != Banda.OUTRA) { "Frequência de escuta em MHz, dentro de uma banda de radioamador." }
        val transmite = num(n.transmite)
        require(transmite != null && Banda.de(transmite) != Banda.OUTRA) { "Frequência de transmissão em MHz (escolha o shift ou digite)." }
        FaixasAnatel.erro(escuta, transmite, n.tipo, n.modo)?.let { throw IllegalArgumentException(it) }
        val uf = n.uf.trim().uppercase()
        require(uf in UFS) { "Informe a UF." }
        require(n.cidade.isNotBlank()) { "Informe a cidade." }
        val pos = lerPosicao(n.posicao)
        require(pos != null) { "Posição: \"latitude, longitude\" (ex.: -15,79, -47,88) ou grid (ex.: GH64be)." }
        val tom = n.tom.takeIf { it.isNotBlank() }?.let { Historico.validar(CampoCorrecao.TOM, it).toDouble() }
        return JSONObject().apply {
            put("indicativo", ind)
            put("tx", formatarMhz(escuta).toDouble())
            put("rx", formatarMhz(transmite).toDouble())
            put("lat", Math.round(pos.lat * 1e6) / 1e6)
            put("lon", Math.round(pos.lon * 1e6) / 1e6)
            put("uf", uf)
            put("cidade", n.cidade.trim())
            put("satelite", n.satelite)
            n.modo?.let { put("modo", it) }
            tom?.let { put("tom", it) }
            num(n.potencia)?.let { put("potencia", it) }
            num(n.altura)?.let { put("altura", it) }
            n.obs.trim().ifBlank { null }?.let { put("obs", it.take(500)) }
            n.comentario.trim().ifBlank { null }?.let { put("comentario", it.take(500)) }
            put("tipo", if (n.tipo == "hotspot") "hotspot" else "repetidora")
            if (n.modo == "D-STAR") {
                val r1 = n.rpt1.takeIf { it.isNotBlank() }?.let { requireNotNull(Dstar.normalizar(it)) { "RPT1 com até 8 caracteres e o módulo no 8º, ex.: PT2AAA B." } }
                    ?: Dstar.rpt1(ind)
                val r2 = n.rpt2.takeIf { it.isNotBlank() }?.let { requireNotNull(Dstar.normalizar(it)) { "RPT2 com até 8 caracteres e G no 8º, ex.: PT2AAA G." } }
                    ?: Dstar.rpt2(ind)
                r1?.let { put("rpt1", it) }
                r2?.let { put("rpt2", it) }
            }
            n.responsavel.trim().ifBlank { null }?.let {
                put("responsavel", requireNotNull(Indicativo.normalizar(it)) { "Indicativo do responsável inválido." })
            }
            n.contato.trim().ifBlank { null }?.let { put("contato", Contato.validar(it)) }
            n.contatoObs.trim().ifBlank { null }?.let { put("contato_obs", it.take(500)) }
        }
    }

    /** Transmissão a partir da escuta e do shift em MHz (ex.: -0.6), formatada. */
    fun comShift(escuta: String, shiftMhz: Double): String? = num(escuta)?.let { formatarMhz(it + shiftMhz) }
}
