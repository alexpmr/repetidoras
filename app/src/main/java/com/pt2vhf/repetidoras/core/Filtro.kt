package com.pt2vhf.repetidoras.core

import java.text.Normalizer

data class Posicao(val lat: Double, val lon: Double)

data class Filtro(
    val texto: String = "",
    /** Item 51: bandas marcadas; todas por padrão. */
    val bandas: Set<Banda> = BANDAS_FILTRO,
    /** Item 51: modos marcados (FM, D-STAR, DMR, C4FM, APRS); todos por padrão. */
    val modos: Set<String> = MODOS.toSet(),
    /** Item 44: situações marcadas; todas por padrão. */
    val situacoes: Set<FiltroSituacao> = FiltroSituacao.entries.toSet(),
    val uf: String? = null,
    val raioKm: Int? = null,
    /** Item 53: Todos, só repetidoras ou só hotspots. */
    val tipo: FiltroTipo = FiltroTipo.TODOS,
    val soFavoritas: Boolean = false,
    /** Só as licenciadas pela Anatel nos últimos 7 dias (item 19). */
    val soNovas: Boolean = false,
) {
    val todasBandas: Boolean get() = bandas.containsAll(BANDAS_FILTRO)
    val todosModos: Boolean get() = modos.containsAll(MODOS)
    val todasSituacoes: Boolean get() = situacoes.size == FiltroSituacao.entries.size

    val ativo: Boolean get() = texto.isNotBlank() || !todasBandas || !todosModos || !todasSituacoes || uf != null || raioKm != null || tipo != FiltroTipo.TODOS || soFavoritas || soNovas
}

/** Item 53: filtro Tipo. */
enum class FiltroTipo(val nome: String) { TODOS("Todos"), REPETIDORAS("Repetidoras"), HOTSPOTS("Hotspot") }

/** Bandas oferecidas no filtro (sem "Outra"). */
val BANDAS_FILTRO: Set<Banda> = Banda.entries.filter { it != Banda.OUTRA }.toSet()

/** Item 50: o filtro guardado entre aberturas (o texto da busca não é guardado). */
object FiltroSalvo {
    fun paraJson(f: Filtro): org.json.JSONObject = org.json.JSONObject().apply {
        put("bandas", org.json.JSONArray(f.bandas.map { it.name }))
        put("modos", org.json.JSONArray(f.modos.toList()))
        put("situacoes", org.json.JSONArray(f.situacoes.map { it.name }))
        put("uf", f.uf ?: org.json.JSONObject.NULL)
        put("raioKm", f.raioKm ?: org.json.JSONObject.NULL)
        put("tipo", f.tipo.name)
        put("soFavoritas", f.soFavoritas); put("soNovas", f.soNovas)
    }

    private fun lista(o: org.json.JSONObject, n: String): List<String>? =
        o.optJSONArray(n)?.let { a -> (0 until a.length()).map { a.optString(it) } }

    /** Lê o que foi guardado; o que faltar ou não for reconhecido fica no padrão. */
    fun de(texto: String?): Filtro {
        val o = runCatching { org.json.JSONObject(texto ?: return Filtro()) }.getOrNull() ?: return Filtro()
        val p = Filtro()
        return Filtro(
            bandas = lista(o, "bandas")?.mapNotNull { n -> BANDAS_FILTRO.firstOrNull { it.name == n } }?.toSet() ?: p.bandas,
            modos = lista(o, "modos")?.filter { it in MODOS }?.toSet() ?: p.modos,
            situacoes = lista(o, "situacoes")?.mapNotNull { n -> FiltroSituacao.entries.firstOrNull { it.name == n } }?.toSet() ?: p.situacoes,
            uf = if (o.isNull("uf")) null else o.optString("uf").ifBlank { null },
            raioKm = if (o.isNull("raioKm") || !o.has("raioKm")) null else o.optInt("raioKm"),
            tipo = FiltroTipo.entries.firstOrNull { it.name == o.optString("tipo") } ?: p.tipo,
            soFavoritas = o.optBoolean("soFavoritas"), soNovas = o.optBoolean("soNovas"),
        )
    }
}

/**
 * Filtro "Situação" pelo selo de confiança (itens 13, 20, 24 e 44), com várias marcadas: Confirmada no ar,
 * Confirmada desligada (provavelmente fora) e Não verificada (nunca aferida ou sem confirmação recente).
 * "Todas" na tela marca ou desmarca as três.
 */
enum class FiltroSituacao(val nome: String) {
    NO_AR("Confirmada no ar"), DESLIGADAS("Confirmada desligada"), NAO_VERIFICADAS("Não verificada");

    companion object {
        fun de(s: Selo): FiltroSituacao = when (s) {
            Selo.CONFIRMADA -> NO_AR
            Selo.PROVAVELMENTE_FORA -> DESLIGADAS
            else -> NAO_VERIFICADAS
        }
    }
}

data class Resultado(
    val repetidora: Repetidora,
    val distanciaKm: Double?,
    val rumoGraus: Double?,
    val confianca: Confianca = Confianca(Selo.NUNCA_AFERIDA),
    /** Item 32: de 1 a 5. */
    val estrelas: Int = 2,
)

fun semAcento(s: String): String =
    Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()

/**
 * Aplica o filtro e ordena: por distância quando há posição; senão por UF, cidade e indicativo.
 * O raio só vale com posição conhecida.
 */
fun filtrar(
    base: List<Repetidora>,
    filtro: Filtro,
    posicao: Posicao?,
    favoritas: Set<String> = emptySet(),
    agora: java.time.Instant = java.time.Instant.now(),
): List<Resultado> {
    val hoje = agora.atOffset(java.time.ZoneOffset.UTC).toLocalDate()
    val termo = semAcento(filtro.texto.trim())
    val freq = filtro.texto.trim().replace(',', '.').takeIf { it.toDoubleOrNull() != null }
    return base.asSequence()
        .filter { filtro.todasBandas || it.banda in filtro.bandas }
        .filter { filtro.todosModos || it.modosFiltro.any { m -> m in filtro.modos } }
        .filter { !filtro.soNovas || Confiabilidade.nova(it, hoje) }
        .filter { filtro.uf == null || it.uf == filtro.uf }
        .filter {
            when (filtro.tipo) {
                FiltroTipo.TODOS -> true
                FiltroTipo.REPETIDORAS -> !it.hotspot
                FiltroTipo.HOTSPOTS -> it.hotspot
            }
        }
        .filter { !filtro.soFavoritas || it.chave in favoritas }
        .filter { r ->
            termo.isEmpty() ||
                semAcento(r.indicativo).contains(termo) ||
                semAcento(r.cidade).contains(termo) ||
                (freq != null && (formatarMhz(r.escuta).startsWith(freq) || formatarMhz(r.transmite).startsWith(freq)))
        }
        .map { r -> r to Confiabilidade.calcular(r, agora) }
        .filter { (_, c) -> FiltroSituacao.de(c.selo) in filtro.situacoes }
        .map { (r, c) ->
            val estrelas = Estrelas.de(r, agora)
            if (posicao == null) Resultado(r, null, null, c, estrelas)
            else Resultado(
                r,
                Geo.distanciaKm(posicao.lat, posicao.lon, r.lat, r.lon),
                Geo.rumoGraus(posicao.lat, posicao.lon, r.lat, r.lon),
                c,
                estrelas,
            )
        }
        .filter { filtro.raioKm == null || it.distanciaKm == null || it.distanciaKm <= filtro.raioKm }
        .let { seq ->
            // Favoritas primeiro; depois por distância, ou por UF, cidade e indicativo sem posição.
            val fav = compareBy<Resultado> { it.repetidora.chave !in favoritas }
            if (posicao != null) seq.sortedWith(fav.thenBy { it.distanciaKm })
            else seq.sortedWith(fav.thenBy { it.repetidora.uf }.thenBy { semAcento(it.repetidora.cidade) }.thenBy { it.repetidora.indicativo })
        }
        .toList()
}
