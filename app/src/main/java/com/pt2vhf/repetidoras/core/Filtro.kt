package com.pt2vhf.repetidoras.core

import java.text.Normalizer

data class Posicao(val lat: Double, val lon: Double)

data class Filtro(
    val texto: String = "",
    val bandas: Set<Banda> = emptySet(),
    /** Um modo por vez (FM, D-STAR, DMR, C4FM, APRS); null = todos. */
    val modo: String? = null,
    /** Item 44: situações marcadas; todas por padrão. */
    val situacoes: Set<FiltroSituacao> = FiltroSituacao.entries.toSet(),
    val uf: String? = null,
    val raioKm: Int? = null,
    val soSatelite: Boolean = false,
    /** Item 43: só hotspots. */
    val soHotspots: Boolean = false,
    val soFavoritas: Boolean = false,
    /** Só as licenciadas pela Anatel nos últimos 7 dias (item 19). */
    val soNovas: Boolean = false,
) {
    val ativo: Boolean get() = texto.isNotBlank() || bandas.isNotEmpty() || modo != null || situacoes.size != FiltroSituacao.entries.size || uf != null || raioKm != null || soSatelite || soHotspots || soFavoritas || soNovas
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
        .filter { filtro.bandas.isEmpty() || it.banda in filtro.bandas }
        .filter { filtro.modo == null || filtro.modo in it.modosFiltro }
        .filter { !filtro.soNovas || Confiabilidade.nova(it, hoje) }
        .filter { filtro.uf == null || it.uf == filtro.uf }
        .filter { !filtro.soSatelite || it.satelite }
        .filter { !filtro.soHotspots || it.hotspot }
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
