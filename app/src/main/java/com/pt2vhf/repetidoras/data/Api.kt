package com.pt2vhf.repetidoras.data

import com.pt2vhf.repetidoras.BuildConfig
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Erro da API do site, com o código e a mensagem para o usuário. */
class ErroApi(val codigo: String, mensagem: String) : Exception(mensagem)

/**
 * API da base colaborativa em www.pt2vhf.com (docs/repetidoras-api.md do PT2VHF-Site).
 * Chamadas bloqueantes: usar fora da thread principal.
 */
object Api {
    const val BASE = "https://www.pt2vhf.com/repetidoras-api/"

    /** Exige login (token). Erros: "token" (entrar de novo), "limite" (tente mais tarde), "app". */
    fun lista(desde: String?, token: String): JSONObject =
        pedir("lista.php" + (desde?.let { "?desde=" + URLEncoder.encode(it, "UTF-8") } ?: ""), null, token)

    fun pedirCodigo(indicativo: String, email: String): JSONObject =
        pedir("pedir_codigo.php", JSONObject().put("indicativo", indicativo).put("email", email), null)

    fun confirmarCodigo(indicativo: String, codigo: String): JSONObject =
        pedir("confirmar_codigo.php", JSONObject().put("indicativo", indicativo).put("codigo", codigo), null)

    /** Login de quem não é radioamador (item 17): só e-mail. */
    fun pedirCodigoVisitante(email: String): JSONObject =
        pedir("pedir_codigo.php", JSONObject().put("email", email).put("visitante", true), null)

    fun confirmarCodigoVisitante(email: String, codigo: String): JSONObject =
        pedir("confirmar_codigo.php", JSONObject().put("email", email).put("codigo", codigo).put("visitante", true), null)

    /** resultado: "no_ar" ou "fora_do_ar". */
    fun verificar(token: String, num: Long, resultado: String, comentario: String?): JSONObject =
        pedir(
            "verificar.php",
            JSONObject().put("num", num).put("resultado", resultado).apply { if (!comentario.isNullOrBlank()) put("comentario", comentario) },
            token,
        )

    fun sugerir(token: String, num: Long, campo: String, valor: String, comentario: String?): JSONObject =
        pedir(
            "sugerir.php",
            JSONObject().put("num", num).put("campo", campo).put("valor", valor)
                .apply { if (!comentario.isNullOrBlank()) put("comentario", comentario) },
            token,
        )

    /** Changelog da repetidora: aferições e correções, com o indicativo de quem fez. */
    fun historico(token: String, num: Long): JSONObject = pedir("historico.php?num=$num", null, token)

    fun pendentes(token: String?, num: Long): JSONObject = pedir("pendentes.php?num=$num", null, token)

    fun confirmar(token: String, historicoId: Long, concorda: Boolean): JSONObject =
        pedir("confirmar.php", JSONObject().put("historico_id", historicoId).put("concorda", concorda), token)

    /** Ficha de um radioamador pelo indicativo exato (item 21). Erros: nao_encontrado, radioamador, limite. */
    fun callbook(token: String, indicativo: String): JSONObject =
        pedir("callbook.php?indicativo=" + URLEncoder.encode(indicativo, "UTF-8"), null, token)

    /** Cargas das fontes (Anatel, dstar.com.br, LABRE-DF...), da mais nova para a mais antiga (público, item 62). */
    fun importacoes(): JSONObject = pedir("changelog.php?origem=importacao", null, null)

    /** Novos radioamadores do mês, só os indicativos (item 63). */
    fun novatos(token: String): JSONObject = pedir("novatos.php", null, token)

    /** Inclusão de repetidora nova (item 25): nasce pendente e aparece quando aprovada. */
    fun incluir(token: String, corpo: JSONObject): JSONObject = pedir("incluir.php", corpo, token)

    /** Sugestões e inclusões aguardando confirmação (público). */
    fun pendentesTodas(token: String?): JSONObject = pedir("pendentes.php", null, token)

    private fun pedir(caminho: String, corpo: JSONObject?, token: String?): JSONObject {
        val conn = URL(BASE + caminho).openConnection() as HttpURLConnection
        conn.instanceFollowRedirects = false
        conn.connectTimeout = 15_000
        conn.readTimeout = 30_000
        conn.setRequestProperty("User-Agent", "PT2VHF-Repetidoras/${BuildConfig.VERSION_NAME}")
        conn.setRequestProperty("Accept", "application/json")
        if (token != null) conn.setRequestProperty("Authorization", "Bearer $token")
        try {
            if (corpo != null) {
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.outputStream.use { it.write(corpo.toString().toByteArray(Charsets.UTF_8)) }
            }
            val codigo = conn.responseCode
            val texto = (if (codigo in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            val json = runCatching { JSONObject(texto) }.getOrNull()
            if (codigo !in 200..299 || json == null) {
                throw ErroApi(
                    json?.optString("erro")?.ifBlank { null } ?: "http_$codigo",
                    json?.optString("mensagem")?.ifBlank { null } ?: "O site não respondeu como esperado (HTTP $codigo).",
                )
            }
            return json
        } finally {
            conn.disconnect()
        }
    }
}
