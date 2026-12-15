package com.pt2vhf.repetidoras

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.pt2vhf.repetidoras.core.Posicao
import com.pt2vhf.repetidoras.data.Registro
import com.pt2vhf.repetidoras.ui.AppRepetidoras
import com.pt2vhf.repetidoras.ui.TemaPt2vhf
import org.osmdroid.config.Configuration

class MainActivity : ComponentActivity() {
    private var posicao by mutableStateOf<Posicao?>(null)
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
        if (savedInstanceState == null) registro.informarSite()
        temPermissao = verificarPermissao()
        if (!temPermissao && savedInstanceState == null) pedirLocalizacao()

        setContent {
            TemaPt2vhf {
                AppRepetidoras(
                    posicao = posicao,
                    temPermissao = temPermissao,
                    onPedirLocalizacao = ::pedirLocalizacao,
                    indicativo = indicativo,
                    onIndicativo = { novo ->
                        registro.indicativo = novo
                        indicativo = novo
                        registro.informarSite()
                    },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        temPermissao = verificarPermissao()
        if (temPermissao) iniciarLocalizacao()
    }

    override fun onStop() {
        super.onStop()
        gerenciador.removeUpdates(ouvinte)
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
                runCatching { gerenciador.requestLocationUpdates(p, 30_000L, 100f, ouvinte, mainLooper) }
            }
        }
    }

    private fun atualizar(local: Location) {
        val atual = melhor
        // Fica com a posição mais recente; com a mesma hora, a mais precisa.
        if (atual == null || local.time > atual.time || (local.time == atual.time && local.accuracy < atual.accuracy)) {
            melhor = local
            posicao = Posicao(local.latitude, local.longitude)
        }
    }
}
