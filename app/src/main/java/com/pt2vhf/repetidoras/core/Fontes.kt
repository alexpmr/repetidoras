package com.pt2vhf.repetidoras.core

import org.json.JSONArray
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Uma carga de fonte (Anatel, dstar.com.br, LABRE-DF...) registrada no changelog.php do site. */
data class CargaFonte(
    val fonte: String,
    /** inclusao, ajuste ou afericao. */
    val tipo: String,
    val dia: LocalDate,
    val quantidade: Int,
    /** Identifica a carga, para avisar uma vez só; muda se a mesma fonte tiver outra carga no dia. */
    val chave: String,
)

/** Item 62: aviso, depois da abertura, de que uma fonte da base foi atualizada. */
object Fontes {
    /** Na primeira vez (sem cargas já vistas) só avisa das recentes, e não do histórico inteiro. */
    const val DIAS_PRIMEIRA_VEZ = 7L

    private val IMPORTACAO = Regex("^importação d[aoe]s? (.+)$")

    /** Nome da fonte pelo comentário gravado na carga; null se não é carga de fonte (triagem, carga inicial...). */
    fun nome(comentario: String): String? = when {
        comentario == "LABRE-DF" -> comentario
        comentario.startsWith("correção pela Anatel") -> "Anatel"
        else -> IMPORTACAO.find(comentario)?.groupValues?.get(1)?.substringBefore(" (")?.removePrefix("KML do ")?.trim()?.ifBlank { null }
    }

    /** Lê os "itens" de changelog.php?origem=importacao, deixando só as cargas de fontes. */
    fun ler(itens: JSONArray, fuso: ZoneId = ZoneId.systemDefault()): List<CargaFonte> =
        (0 until itens.length()).mapNotNull { i ->
            val o = itens.getJSONObject(i)
            val comentario = o.optString("fonte")
            val fonte = nome(comentario) ?: return@mapNotNull null
            val tipo = o.optString("tipo").takeIf { it in setOf("inclusao", "ajuste", "afericao") } ?: return@mapNotNull null
            val quando = o.optString("quando")
            // A aferição da LABRE-DF vem só com o dia (meia-noite UTC): não converte o fuso, senão volta um dia.
            val dia = runCatching {
                if (tipo == "afericao") LocalDate.parse(quando.take(10)) else Instant.parse(quando).atZone(fuso).toLocalDate()
            }.getOrNull() ?: return@mapNotNull null
            val n = o.optInt("n", 0)
            CargaFonte(fonte, tipo, dia, o.optInt("repetidoras", n), "$comentario|$tipo|$quando|$n")
        }

    /** Cargas ainda não avisadas. [vistas] null = primeira vez. */
    fun aAvisar(cargas: List<CargaFonte>, vistas: Set<String>?, hoje: LocalDate): List<CargaFonte> =
        if (vistas == null) cargas.filter { !it.dia.isBefore(hoje.minusDays(DIAS_PRIMEIRA_VEZ)) }
        else cargas.filter { it.chave !in vistas }

    /** Uma linha por fonte, da mais nova para a mais antiga: "Anatel (25/12/2026): 30 repetidoras novas". */
    fun linhas(cargas: List<CargaFonte>): List<String> =
        cargas.groupBy { it.fonte }.entries.sortedByDescending { (_, c) -> c.maxOf { it.dia } }.map { (fonte, c) ->
            fun total(tipo: String) = c.filter { it.tipo == tipo }.sumOf { it.quantidade }
            val partes = listOfNotNull(
                total("inclusao").takeIf { it > 0 }?.let { if (it == 1) "1 repetidora nova" else "$it repetidoras novas" },
                total("ajuste").takeIf { it > 0 }?.let { if (it == 1) "1 repetidora corrigida" else "$it repetidoras corrigidas" },
                total("afericao").takeIf { it > 0 }?.let { if (it == 1) "1 repetidora aferida" else "$it repetidoras aferidas" },
            )
            "$fonte (${formatarData(c.maxOf { it.dia }.toString())})" + if (partes.isEmpty()) "" else ": " + partes.joinToString(", ")
        }
}
