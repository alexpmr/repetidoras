package com.pt2vhf.repetidoras.data

import android.content.Context
import com.pt2vhf.repetidoras.core.BaseRepetidoras
import com.pt2vhf.repetidoras.core.Repetidora
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Base local: a cópia sincronizada com o site (arquivo no aparelho) ou, antes da primeira sincronização,
 * a base empacotada no app. Funciona sem internet.
 */
class Base(private val contexto: Context) {
    private val arquivo = File(contexto.filesDir, "repetidoras-sincronizadas.json")

    /** "agora" da última resposta do site, para pedir só o que mudou depois. */
    private var desde: String? = null

    fun carregar(): List<Repetidora> {
        runCatching {
            if (arquivo.exists()) {
                val o = JSONObject(arquivo.readText())
                desde = o.optString("agora").ifBlank { null }
                return BaseRepetidoras.ler(o.toString())
            }
        }
        desde = null
        return BaseRepetidoras.ler(contexto.assets.open("repetidoras.json").bufferedReader().use { it.readText() })
    }

    /** Baixa do site o que mudou e devolve a base nova (null se nada mudou). Lança exceção sem rede. */
    fun sincronizar(atual: List<Repetidora>): List<Repetidora>? {
        val resposta = Api.lista(desde)
        val doSite = BaseRepetidoras.lerLista(resposta.getJSONArray("repetidoras"))
        val agora = resposta.optString("agora").ifBlank { null }
        val nova = when {
            // Primeira vez: a lista completa do site substitui a base empacotada.
            desde == null -> doSite.filter { !it.second }.map { it.first }.takeIf { it.isNotEmpty() } ?: return null
            doSite.isEmpty() -> { salvar(atual, agora); return null }
            else -> BaseRepetidoras.mesclar(atual, doSite)
        }
        salvar(nova, agora)
        return nova
    }

    /** Troca uma repetidora (ex.: depois de indicar o funcionamento) e grava. */
    fun atualizar(atual: List<Repetidora>, nova: Repetidora): List<Repetidora> {
        val lista = atual.map { if (it.num == nova.num || it.chave == nova.chave) nova else it }
        if (desde != null) salvar(lista, desde)
        return lista
    }

    private fun salvar(lista: List<Repetidora>, agora: String?) {
        if (agora == null) return
        val o = JSONObject().put("agora", agora).put("repetidoras", JSONArray().apply { lista.forEach { put(BaseRepetidoras.paraJson(it)) } })
        val tmp = File(arquivo.path + ".tmp")
        tmp.writeText(o.toString())
        tmp.renameTo(arquivo)
        desde = agora
    }
}
