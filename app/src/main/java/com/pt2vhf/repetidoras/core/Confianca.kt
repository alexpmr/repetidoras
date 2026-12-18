package com.pt2vhf.repetidoras.core

import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

/** Uma aferição: [noAr] true = no ar, false = fora do ar; [em] em ISO (data ou data e hora). */
data class Afericao(val indicativo: String, val noAr: Boolean, val em: String)

/** Selo de confiança (item 20 do backlog). */
enum class Selo { CONFIRMADA, SEM_RECENTE, PROVAVELMENTE_FORA, NUNCA_AFERIDA }

data class Confianca(
    val selo: Selo,
    /** Votos na janela de 30 dias (um por indicativo). */
    val noAr: Int = 0,
    val fora: Int = 0,
    /** Aferição mais recente conhecida, se houver. */
    val ultima: Afericao? = null,
    val licencaVencida: Boolean = false,
)

object Confiabilidade {
    const val JANELA_DIAS = 30L
    const val NOVA_DIAS = 7L

    fun instante(iso: String): Instant? = runCatching {
        if (iso.length <= 10) LocalDate.parse(iso).atStartOfDay().toInstant(ZoneOffset.UTC)
        else OffsetDateTime.parse(iso).toInstant()
    }.getOrNull()

    fun data(iso: String): LocalDate? = runCatching { LocalDate.parse(iso.take(10)) }.getOrNull()

    /** Licença vencida: validade anterior a hoje. Sem dado da Anatel, não marca. */
    fun licencaVencida(r: Repetidora, hoje: LocalDate): Boolean =
        r.licencaValidade?.let(::data)?.isBefore(hoje) == true

    /** Licenciada pela Anatel nos últimos 7 dias (item 19). */
    fun nova(r: Repetidora, hoje: LocalDate): Boolean =
        r.licenciadaEm?.let(::data)?.let { !it.isAfter(hoje) && ChronoUnit.DAYS.between(it, hoje) <= NOVA_DIAS } == true

    /**
     * Regra aprovada pelo Alex (15/12): só as aferições dos últimos 30 dias, uma por indicativo (a mais recente);
     * vale a maioria; empate decide a mais recente. Licença vencida = provavelmente fora.
     * Sem a lista de aferições do site, usa a última situação conhecida como um único voto.
     */
    fun calcular(r: Repetidora, agora: Instant): Confianca {
        val hoje = agora.atOffset(ZoneOffset.UTC).toLocalDate()
        val vencida = licencaVencida(r, hoje)
        val todas = r.afericoes.ifEmpty {
            val em = r.verificadaEm
            when {
                em == null -> emptyList()
                r.situacao == "fora_do_ar" || r.situacao == "desativada" -> listOf(Afericao(r.verificadaPor ?: "?", false, em))
                else -> listOf(Afericao(r.verificadaPor ?: "?", true, em))
            }
        }.mapNotNull { a -> instante(a.em)?.let { a to it } }
        val porIndicativo = todas.groupBy { it.first.indicativo }.map { (_, l) -> l.maxBy { it.second } }
        val ultima = porIndicativo.maxByOrNull { it.second }?.first
        val limite = agora.minus(JANELA_DIAS, ChronoUnit.DAYS)
        val recentes = porIndicativo.filter { !it.second.isBefore(limite) }
        val noAr = recentes.count { it.first.noAr }
        val fora = recentes.size - noAr
        val selo = when {
            vencida -> Selo.PROVAVELMENTE_FORA
            recentes.isNotEmpty() -> when {
                noAr > fora -> Selo.CONFIRMADA
                fora > noAr -> Selo.PROVAVELMENTE_FORA
                else -> if (recentes.maxBy { it.second }.first.noAr) Selo.CONFIRMADA else Selo.PROVAVELMENTE_FORA
            }
            ultima != null -> Selo.SEM_RECENTE
            else -> Selo.NUNCA_AFERIDA
        }
        return Confianca(selo, noAr, fora, ultima, vencida)
    }

    /** Texto do selo para o detalhe: "No ar, confirmada por 3 colegas, a última há 5 dias". */
    fun descrever(c: Confianca, r: Repetidora, agora: Instant): String {
        val dias = c.ultima?.let { instante(it.em) }?.let { ChronoUnit.DAYS.between(it, agora).coerceAtLeast(0) }
        val ha = when (dias) { null -> null; 0L -> "hoje"; 1L -> "há 1 dia"; else -> "há $dias dias" }
        val ultima = ha?.let { ", a última $it" } ?: ""
        val divergencia = if (c.noAr > 0 && c.fora > 0) " (${c.noAr} no ar, ${c.fora} fora)" else ""
        fun colegas(n: Int) = if (n == 1) "1 colega" else "$n colegas"
        return when {
            c.licencaVencida -> "Provavelmente fora: licença vencida em ${formatarData(r.licencaValidade ?: "")}"
            c.selo == Selo.CONFIRMADA -> "No ar, confirmada por ${colegas(c.noAr)}$ultima$divergencia"
            c.selo == Selo.PROVAVELMENTE_FORA ->
                "Provavelmente fora: ${colegas(c.fora)} ${if (c.fora == 1) "indicou" else "indicaram"} fora do ar$ultima$divergencia"
            c.selo == Selo.SEM_RECENTE ->
                "Sem confirmação recente: última aferição " + (if (c.ultima?.noAr == true) "no ar" else "fora do ar") + (ha?.let { ", $it" } ?: "")
            else -> "Nunca aferida"
        }
    }
}

/** Item 32: de 1 a 5 estrelas, a partir do selo de confiança e da situação da licença na Anatel. */
object Estrelas {
    fun de(r: Repetidora, agora: Instant): Int {
        // Selo só pelas aferições (a licença entra abaixo, com o tempo de atraso).
        val c = Confiabilidade.calcular(r.copy(licencaValidade = null), agora)
        var n = when (c.selo) {
            Selo.PROVAVELMENTE_FORA -> 1
            Selo.NUNCA_AFERIDA -> 2
            Selo.SEM_RECENTE -> 3
            Selo.CONFIRMADA -> if (c.noAr >= 2 && c.fora == 0) 5 else 4
        }
        val hoje = agora.atOffset(ZoneOffset.UTC).toLocalDate()
        val validade = r.licencaValidade?.let(Confiabilidade::data)
        if (validade != null && validade.isBefore(hoje)) {
            val atraso = ChronoUnit.DAYS.between(validade, hoje)
            n = when {
                atraso > 365 -> 1
                atraso > 30 -> n - 2
                else -> n - 1
            }
        }
        return n.coerceIn(1, 5)
    }
}
