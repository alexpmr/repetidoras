package com.pt2vhf.repetidoras.data

import android.content.Context
import com.pt2vhf.repetidoras.core.BaseRepetidoras
import com.pt2vhf.repetidoras.core.Repetidora
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Base local: a cópia baixada do site e guardada no aparelho. O APK não traz a base; ela é baixada inteira
 * na primeira vez (com login) e depois só o que mudou. Com a cópia salva, funciona sem internet.
 */
class Base(private val contexto: Context) {
    private val arquivo = File(contexto.filesDir, "repetidoras-sincronizadas.json")

    /** "agora" da última resposta do site, para pedir só o que mudou depois. */
    private var desde: String? = null

    /** Cópia salva no aparelho, ou null se ainda não foi baixada (ou se perdeu). */
    fun carregar(): List<Repetidora>? {
        runCatching {
            if (arquivo.exists()) {
                val o = JSONObject(arquivo.readText())
                desde = o.optString("agora").ifBlank { null }
                val lista = BaseRepetidoras.ler(o.toString()).takeIf { it.isNotEmpty() && desde != null }
                // Cópia de antes da 0.8.0 não tem licença nem aferições: usa enquanto baixa tudo de novo, uma vez.
                if (o.optInt("versao", 1) < VERSAO) desde = null
                return lista
            }
        }
        desde = null
        return null
    }

    /**
     * Baixa do site: tudo, se não há cópia salva; senão só o que mudou desde o último "agora".
     * Devolve a base nova (null se nada mudou). Lança [ErroApi] ou exceção de rede.
     */
    fun sincronizar(atual: List<Repetidora>?, token: String): List<Repetidora>? {
        if (atual == null) desde = null
        val resposta = Api.lista(desde, token)
        val doSite = BaseRepetidoras.lerLista(resposta.getJSONArray("repetidoras"))
        val agora = resposta.optString("agora").ifBlank { null }
        val nova = when {
            // Primeira vez (ou cópia perdida): a lista completa do site vira a base.
            atual == null || desde == null -> doSite.filter { !it.second }.map { it.first }.takeIf { it.isNotEmpty() } ?: return null
            doSite.isEmpty() -> { salvar(atual, agora); return null }
            else -> BaseRepetidoras.mesclar(atual, doSite)
        }
        salvar(nova, agora)
        return nova
    }

    /** Troca uma repetidora (ex.: depois de indicar o funcionamento) e grava. */
    fun atualizar(atual: List<Repetidora>, nova: Repetidora): List<Repetidora> {
        val existe = atual.any { (nova.num != null && it.num == nova.num) || it.chave == nova.chave }
        val lista = if (existe) atual.map { if ((nova.num != null && it.num == nova.num) || it.chave == nova.chave) nova else it }
        else atual + nova // inclusão aprovada (item 25)
        if (desde != null) salvar(lista, desde)
        return lista
    }

    companion object {
        /** Formato da cópia salva: 2 = com licença e aferições (0.8.0). O endereço (0.10.0) chega pelo incremental. */
        const val VERSAO = 3 // 3: responsavel e fistel (18/12), força uma sincronização completa
    }

    private fun salvar(lista: List<Repetidora>, agora: String?) {
        if (agora == null) return
        val o = JSONObject().put("versao", VERSAO).put("agora", agora).put("repetidoras", JSONArray().apply { lista.forEach { put(BaseRepetidoras.paraJson(it)) } })
        val tmp = File(arquivo.path + ".tmp")
        tmp.writeText(o.toString())
        tmp.renameTo(arquivo)
        desde = agora
    }
}
