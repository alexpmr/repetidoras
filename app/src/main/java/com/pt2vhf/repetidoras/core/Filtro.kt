package com.pt2vhf.repetidoras.core

import java.text.Normalizer

data class Posicao(val lat: Double, val lon: Double)

data class Filtro(
    val texto: String = "",
    val bandas: Set<Banda> = emptySet(),
    /** Um modo por vez (FM, D-STAR, DMR, C4FM); null = todos. */
    val modo: String? = null,
    val situacao: FiltroSituacao = FiltroSituacao.TODAS,
    val uf: String? = null,
    val raioKm: Int? = null,
    val soSatelite: Boolean = false,
    val soFavoritas: Boolean = false,
) {
    val ativo: Boolean get() = texto.isNotBlank() || bandas.isNotEmpty() || modo != null || situacao != FiltroSituacao.TODAS || uf != null || raioKm != null || soSatelite || soFavoritas
}

enum class FiltroSituacao(val nome: String) { TODAS("Todas"), NO_AR("No ar"), DESLIGADAS("Desligadas") }

data class Resultado(val repetidora: Repetidora, val distanciaKm: Double?, val rumoGraus: Double?)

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
): List<Resultado> {
    val termo = semAcento(filtro.texto.trim())
    val freq = filtro.texto.trim().replace(',', '.').takeIf { it.toDoubleOrNull() != null }
    return base.asSequence()
        .filter { filtro.bandas.isEmpty() || it.banda in filtro.bandas }
        .filter { filtro.modo == null || filtro.modo in it.modosFiltro }
        .filter {
            when (filtro.situacao) {
                FiltroSituacao.TODAS -> true
                FiltroSituacao.NO_AR -> it.estado == Estado.NO_AR
                FiltroSituacao.DESLIGADAS -> it.estado == Estado.FORA_DO_AR
            }
        }
        .filter { filtro.uf == null || it.uf == filtro.uf }
        .filter { !filtro.soSatelite || it.satelite }
        .filter { !filtro.soFavoritas || it.chave in favoritas }
        .filter { r ->
            termo.isEmpty() ||
                semAcento(r.indicativo).contains(termo) ||
                semAcento(r.cidade).contains(termo) ||
                (freq != null && (formatarMhz(r.escuta).startsWith(freq) || formatarMhz(r.transmite).startsWith(freq)))
        }
        .map { r ->
            if (posicao == null) Resultado(r, null, null)
            else Resultado(
                r,
                Geo.distanciaKm(posicao.lat, posicao.lon, r.lat, r.lon),
                Geo.rumoGraus(posicao.lat, posicao.lon, r.lat, r.lon),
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
