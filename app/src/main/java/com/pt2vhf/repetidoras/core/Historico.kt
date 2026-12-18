package com.pt2vhf.repetidoras.core

import org.json.JSONArray
import org.json.JSONObject

/** Uma linha do histórico de uma repetidora (historico.php e pendentes.php do site). */
data class EntradaHistorico(
    val id: Long?,
    val criadoEm: String,
    val indicativo: String,
    /** verificacao, sugestao, inclusao, remocao ou restauracao. */
    val tipo: String,
    /** Só em verificação: no_ar ou fora_do_ar. */
    val resultado: String?,
    val campo: String?,
    val valorAntigo: String?,
    val valorNovo: String?,
    val comentario: String?,
    /** aplicada, pendente ou rejeitada. */
    val estado: String?,
    val sim: Int = 0,
    val nao: Int = 0,
)

/** Campos que dá para corrigir pelo app, com o nome na visão do radioamador. */
enum class CampoCorrecao(val campo: String, val nome: String) {
    // Na base, rx/tx são da estação: o radioamador escuta no tx e transmite no rx.
    ESCUTA("tx", "Frequência de escuta (MHz)"),
    TRANSMITE("rx", "Frequência de transmissão (MHz)"),
    TOM("tom", "Tom CTCSS (Hz)"),
    MODO("modo", "Modo"),
    OBS("obs", "Observação da repetidora"),
    RPT1("rpt1", "RPT1 (D-STAR)"),
    RPT2("rpt2", "RPT2 (D-STAR)"),
    RESPONSAVEL("responsavel", "Indicativo do responsável"),
    CONTATO("contato", "Contato do responsável (e-mail ou telefone)"),
    CONTATO_OBS("contato_obs", "Observação do responsável"),
    TIPO("tipo", "Tipo (repetidora ou hotspot)"),
    ;

    companion object {
        fun de(campo: String?): CampoCorrecao? = entries.firstOrNull { it.campo == campo }
    }
}

/** Item 39: tons CTCSS padrão, em Hz. */
val TONS_CTCSS = listOf(
    67.0, 69.3, 71.9, 74.4, 77.0, 79.7, 82.5, 85.4, 88.5, 91.5, 94.8, 97.4, 100.0, 103.5, 107.2, 110.9, 114.8, 118.8,
    123.0, 127.3, 131.8, 136.5, 141.3, 146.2, 150.0, 151.4, 156.7, 159.8, 162.2, 165.5, 167.9, 171.3, 173.8, 177.3,
    179.9, 183.5, 186.2, 189.9, 192.8, 196.6, 199.5, 203.5, 206.5, 210.7, 218.1, 225.7, 229.1, 233.6, 241.8, 250.3, 254.1,
)


object Historico {
    /**
     * Item 40: regra de frequências ao corrigir escuta ou transmissão, com o outro valor como está. Null quando
     * pode enviar. Se a repetidora já está fora da regra, não bloqueia (a correção pode levar dois passos).
     */
    fun erroFrequencia(r: Repetidora, campo: CampoCorrecao, valor: String): String? {
        val v = valor.trim().replace(',', '.').toDoubleOrNull() ?: return null
        val (e, t) = when (campo) {
            CampoCorrecao.ESCUTA -> v to r.transmite
            CampoCorrecao.TRANSMITE -> r.escuta to v
            else -> return null
        }
        if (FaixasAnatel.erro(r.escuta, r.transmite, r.tipo, r.modo) != null) return null
        return FaixasAnatel.erro(e, t, r.tipo, r.modo)
    }

    private fun texto(o: JSONObject, n: String): String? =
        if (!o.has(n) || o.isNull(n)) null else o.optString(n).trim().ifBlank { null }

    fun de(o: JSONObject): EntradaHistorico = EntradaHistorico(
        id = when {
            o.has("historico_id") && !o.isNull("historico_id") -> o.getLong("historico_id")
            o.has("id") && !o.isNull("id") -> o.optLong("id")
            else -> null
        },
        criadoEm = texto(o, "criado_em") ?: "",
        indicativo = texto(o, "indicativo") ?: "?",
        tipo = texto(o, "tipo") ?: texto(o, "acao") ?: "sugestao",
        resultado = texto(o, "resultado"),
        campo = texto(o, "campo"),
        valorAntigo = texto(o, "valor_antigo"),
        valorNovo = texto(o, "valor_novo"),
        comentario = texto(o, "comentario"),
        estado = texto(o, "estado") ?: if (o.has("sim")) "pendente" else null,
        sim = o.optInt("sim", 0),
        nao = o.optInt("nao", 0),
    )

    fun lista(a: JSONArray?): List<EntradaHistorico> =
        if (a == null) emptyList() else (0 until a.length()).map { de(a.getJSONObject(it)) }

    /** Quem fez: "PT2PAG", ou "PT2PAG (LABRE-DF)" nas aferições da LABRE. */
    fun autor(e: EntradaHistorico): String =
        if (e.comentario == "LABRE-DF") "${e.indicativo} (LABRE-DF)" else e.indicativo

    /** Comentário a mostrar (o marcador LABRE-DF já vai junto do autor). */
    fun comentario(e: EntradaHistorico): String? = e.comentario?.takeIf { it != "LABRE-DF" }

    /** Frase da entrada para o changelog: "Sugeriu tom 88,5 Hz (era 67,0 Hz)". */
    fun descrever(e: EntradaHistorico): String {
        val nomeCampo = CampoCorrecao.de(e.campo)?.nome?.substringBefore(" (")?.lowercase() ?: e.campo
        return when (e.tipo) {
            "verificacao" -> when (e.resultado) {
                "no_ar" -> "Aferiu: no ar"
                "fora_do_ar" -> "Aferiu: fora do ar"
                else -> "Aferiu"
            }
            "inclusao" -> "Incluiu a repetidora"
            "restauracao" -> "Restaurou a repetidora"
            "remocao" -> "Pediu a remoção"
            else -> buildString {
                append(if (e.estado == "aplicada") "Corrigiu " else "Sugeriu ")
                append(nomeCampo ?: "dado")
                e.valorNovo?.let { append(": ").append(it) }
                e.valorAntigo?.let { append(" (era ").append(it).append(")") }
            }
        }
    }

    /**
     * Confere e normaliza o valor sugerido. Devolve o valor a enviar, ou lança IllegalArgumentException com a
     * mensagem para o usuário.
     */
    fun validar(campo: CampoCorrecao, valor: String): String {
        val v = valor.trim()
        require(v.isNotEmpty()) { "Informe o valor." }
        return when (campo) {
            CampoCorrecao.ESCUTA, CampoCorrecao.TRANSMITE -> {
                val mhz = v.replace(',', '.').toDoubleOrNull()
                require(mhz != null && Banda.de(mhz) != Banda.OUTRA) { "Frequência em MHz dentro de uma banda de radioamador, ex.: 147,330." }
                formatarMhz(mhz)
            }
            CampoCorrecao.TOM -> {
                val hz = v.replace(',', '.').removeSuffix("Hz").trim().toDoubleOrNull()
                require(hz != null && hz in 60.0..260.0) { "Tom CTCSS em Hz, ex.: 88,5." }
                String.format(java.util.Locale.ROOT, "%.1f", hz)
            }
            CampoCorrecao.MODO -> {
                val m = normalizarModo(v)
                require(m in MODOS) { "Modo: ${MODOS.joinToString(", ")}." }
                m
            }
            CampoCorrecao.OBS, CampoCorrecao.CONTATO_OBS -> v.take(500)
            CampoCorrecao.RPT1, CampoCorrecao.RPT2 ->
                requireNotNull(Dstar.normalizar(v)) { "RPT com até 8 caracteres e o módulo no 8º, ex.: PT2AAA B." }
            CampoCorrecao.CONTATO -> Contato.validar(v)
            CampoCorrecao.RESPONSAVEL -> requireNotNull(Indicativo.normalizar(v)) { "Indicativo do responsável inválido, ex.: PY2XYZ." }
            CampoCorrecao.TIPO -> {
                val t = semAcento(v).trim()
                require(t == "repetidora" || t == "hotspot") { "Tipo: repetidora ou hotspot." }
                t
            }
        }
    }
}
