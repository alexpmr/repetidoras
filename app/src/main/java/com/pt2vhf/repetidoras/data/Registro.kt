package com.pt2vhf.repetidoras.data

import android.content.Context
import com.pt2vhf.repetidoras.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Indicativo do usuário (cadastro obrigatório) e registro no site www.pt2vhf.com, como nos outros apps PT2VHF. */
class Registro(contexto: Context) {
    private val prefs = contexto.getSharedPreferences("pt2vhf", Context.MODE_PRIVATE)

    var indicativo: String?
        get() = prefs.getString("indicativo", null)
        set(valor) { prefs.edit().putString("indicativo", valor).apply() }

    /** Token da API do site (login por indicativo + código por e-mail). */
    var token: String?
        get() = prefs.getString("token", null)
        set(valor) { prefs.edit().putString("token", valor).apply() }

    /** "Não sou radioamador" (item 17): usa o app com login só por e-mail, sem aferir nem sugerir. */
    var visitante: Boolean
        get() = prefs.getBoolean("visitante", false)
        set(valor) { prefs.edit().putBoolean("visitante", valor).apply() }

    var email: String?
        get() = prefs.getString("email", null)
        set(valor) { prefs.edit().putString("email", valor).apply() }

    /** Repetidoras novas (licenciadas na semana) já avisadas, para não repetir o aviso. */
    var novasAvisadas: Set<String>
        get() = prefs.getStringSet("novas_avisadas", emptySet())?.toSet() ?: emptySet()
        set(valor) { prefs.edit().putStringSet("novas_avisadas", valor).apply() }

    /** Chaves (Repetidora.chave) das repetidoras favoritas. */
    var favoritas: Set<String>
        get() = prefs.getStringSet("favoritas", emptySet())?.toSet() ?: emptySet()
        set(valor) { prefs.edit().putStringSet("favoritas", valor).apply() }

    /**
     * Informa ao site só o indicativo (nunca a posição), na mesma consulta de versão dos outros apps.
     * Falhas são ignoradas: o app funciona sem internet.
     */
    fun informarSite() {
        if (visitante) return
        val call = indicativo ?: return
        Thread {
            runCatching {
                val url = URL("$ENDPOINT&call=" + URLEncoder.encode(call, "UTF-8"))
                val conn = url.openConnection() as HttpURLConnection
                conn.instanceFollowRedirects = false
                conn.connectTimeout = 10_000
                conn.readTimeout = 10_000
                conn.setRequestProperty("User-Agent", "PT2VHF-Repetidoras/${BuildConfig.VERSION_NAME}")
                try {
                    conn.responseCode
                } finally {
                    conn.disconnect()
                }
            }
        }.start()
    }

    companion object {
        const val ENDPOINT = "https://www.pt2vhf.com/update.php?product=repetidoras"
    }
}
