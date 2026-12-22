package com.pt2vhf.repetidoras

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability
import com.pt2vhf.repetidoras.core.Geo
import com.pt2vhf.repetidoras.core.Posicao
import com.pt2vhf.repetidoras.data.Registro
import com.pt2vhf.repetidoras.ui.AppRepetidoras
import com.pt2vhf.repetidoras.ui.TemaPt2vhf
import org.osmdroid.config.Configuration

class MainActivity : ComponentActivity() {
    private var posicao by mutableStateOf<Posicao?>(null)
    private var rumoGps by mutableStateOf<Float?>(null)
    // Versão nova já aprovada e disponível na Google Play para este aparelho.
    private var atualizacao by mutableStateOf<AppUpdateInfo?>(null)
    private var versaoSite by mutableStateOf<String?>(null)
    private var urlLoja: String? = null // "url" do campo "play" do site
    private var adiada = false // "Depois": não pergunta de novo até reabrir o app
    private val atualizador by lazy { AppUpdateManagerFactory.create(this) }
    // Item 57: se a pessoa cancelar a atualização imediata, não insiste até reabrir o app (o aviso continua).
    private var tentouAutomatica = false
    private val abrirAtualizacao =
        registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
            if (r.resultCode != RESULT_OK) tentouAutomatica = true
        }
    private val manipulador by lazy { android.os.Handler(mainLooper) }
    // Sem nova leitura do GPS em 12 s, deixa de usar o rumo dele (volta ao magnetômetro).
    private val expirarRumo = Runnable { rumoGps = null }
    private var melhor: Location? = null
    private var temPermissao by mutableStateOf(false)
    private val registro by lazy { Registro(this) }
    private var indicativo by mutableStateOf<String?>(null)
    private val gerenciador by lazy { getSystemService(LOCATION_SERVICE) as LocationManager }

    // Objeto com todos os métodos: no Android 8–10 a interface ainda não tem implementações padrão.
    private val ouvinte = object : LocationListener {
        override fun onLocationChanged(location: Location) = atualizar(location)
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
        @Deprecated("Exigido no Android 8–10")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    }

    private val pedirPermissao =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            temPermissao = verificarPermissao()
            if (temPermissao) iniciarLocalizacao()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().userAgentValue = "PT2VHF-Repetidoras/${BuildConfig.VERSION_NAME}"
        Configuration.getInstance().osmdroidBasePath = filesDir
        Configuration.getInstance().osmdroidTileCache = filesDir.resolve("tiles")

        indicativo = registro.indicativo
        // Ao abrir: registra o indicativo e confere no site se há versão nova aprovada na Play (item 22).
        if (savedInstanceState == null) registro.informarSite { nome, url -> runOnUiThread { urlLoja = url; if (!adiada) versaoSite = nome } }
        temPermissao = verificarPermissao()
        if (!temPermissao && savedInstanceState == null) pedirLocalizacao()

        setContent {
            TemaPt2vhf {
                AppRepetidoras(
                    posicao = posicao,
                    rumoGps = rumoGps,
                    novaVersao = if (atualizacao != null) (versaoSite ?: "") else versaoSite,
                    onAtualizar = { if (atualizacao != null) iniciarAtualizacao() else abrirLoja() },
                    onAdiarAtualizacao = { atualizacao = null; versaoSite = null; adiada = true },
                    temPermissao = temPermissao,
                    onPedirLocalizacao = ::pedirLocalizacao,
                    indicativo = indicativo,
                    onIndicativo = { novo ->
                        registro.indicativo = novo
                        indicativo = novo
                        registro.informarSite()
                    },
                    onFechar = { gerenciador.removeUpdates(ouvinte); finishAndRemoveTask() },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        verificarAtualizacao()
    }

    /** Só a Play sabe se há versão nova aprovada; instalado fora da Play, não acha nada. */
    private fun verificarAtualizacao() {
        runCatching {
            atualizador.appUpdateInfo.addOnSuccessListener { info ->
                when {
                    // Atualização já começada e interrompida: retoma.
                    info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS -> {
                        atualizacao = info
                        iniciarAtualizacao()
                    }
                    info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                        info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> {
                            // Item 57: a cada abertura, com versão nova na Play, já começa a atualização imediata.
                            atualizacao = info
                            if (!tentouAutomatica) { tentouAutomatica = true; iniciarAtualizacao() }
                            else if (adiada) atualizacao = null
                        }
                    else -> atualizacao = null
                }
            }
        }
    }

    /** Página do app na Play Store (app da loja; sem ele, no navegador). */
    private fun abrirLoja() {
        versaoSite = null
        val id = packageName
        val url = urlLoja ?: "market://details?id=$id"
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            .onFailure { runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$id"))) } }
    }

    private fun iniciarAtualizacao() {
        val info = atualizacao ?: return
        runCatching {
            atualizador.startUpdateFlowForResult(info, abrirAtualizacao, AppUpdateOptions.defaultOptions(AppUpdateType.IMMEDIATE))
        }
        atualizacao = null
    }

    override fun onStart() {
        super.onStart()
        temPermissao = verificarPermissao()
        if (temPermissao) iniciarLocalizacao()
    }

    override fun onStop() {
        super.onStop()
        tentouAutomatica = false // ao reabrir o app, tenta a atualização de novo (item 57)
        gerenciador.removeUpdates(ouvinte)
        manipulador.removeCallbacks(expirarRumo)
        rumoGps = null
    }

    private fun pedirLocalizacao() {
        pedirPermissao.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }

    private fun verificarPermissao(): Boolean =
        listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION).any {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }

    @SuppressLint("MissingPermission")
    private fun iniciarLocalizacao() {
        gerenciador.removeUpdates(ouvinte)
        val provedores = gerenciador.getProviders(true)
            .filter { it == LocationManager.GPS_PROVIDER || it == LocationManager.NETWORK_PROVIDER || it == LocationManager.PASSIVE_PROVIDER }
        for (p in provedores) {
            runCatching { gerenciador.getLastKnownLocation(p) }.getOrNull()?.let(::atualizar)
            if (p != LocationManager.PASSIVE_PROVIDER) {
                // GPS a cada 2 s para o rumo de deslocamento (item 15); rede só para a posição.
                val (intervalo, metros) = if (p == LocationManager.GPS_PROVIDER) 2_000L to 0f else 30_000L to 100f
                runCatching { gerenciador.requestLocationUpdates(p, intervalo, metros, ouvinte, mainLooper) }
            }
        }
    }

    private fun atualizar(local: Location) {
        if (local.provider == LocationManager.GPS_PROVIDER) {
            rumoGps = Geo.rumoGps(
                local.hasBearing(), local.bearing,
                if (local.hasSpeed()) local.speed else null,
                // Idade pelo relógio de boot: o relógio do sistema pode estar atrás da hora do GPS, o que dava
                // idade negativa e descartava o rumo do GPS em movimento (item 29).
                (android.os.SystemClock.elapsedRealtimeNanos() - local.elapsedRealtimeNanos) / 1_000_000,
            )
            manipulador.removeCallbacks(expirarRumo)
            if (rumoGps != null) manipulador.postDelayed(expirarRumo, 12_000L)
        }
        val atual = melhor
        // Fica com a posição mais recente; com a mesma hora, a mais precisa.
        if (atual == null || local.time > atual.time || (local.time == atual.time && local.accuracy < atual.accuracy)) {
            melhor = local
            // Só republica a posição depois de 50 m, para não refazer lista e mapa a cada leitura do GPS.
            val antes = posicao
            if (antes == null || Geo.distanciaKm(antes.lat, antes.lon, local.latitude, local.longitude) >= 0.05) {
                posicao = Posicao(local.latitude, local.longitude)
            }
        }
    }
}
