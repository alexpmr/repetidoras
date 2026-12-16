package com.pt2vhf.repetidoras.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.pt2vhf.repetidoras.core.Confiabilidade
import com.pt2vhf.repetidoras.core.Selo
import com.pt2vhf.repetidoras.core.Posicao
import com.pt2vhf.repetidoras.core.Repetidora
import com.pt2vhf.repetidoras.core.Resultado
import com.pt2vhf.repetidoras.core.formatarMhz
import com.pt2vhf.repetidoras.core.formatarShift
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

@Composable
fun TelaMapa(
    resultados: List<Resultado>,
    posicao: Posicao?,
    temPermissao: Boolean,
    favoritas: Set<String>,
    foco: Repetidora?,
    onAbrir: (Repetidora) -> Unit,
) {
    val contexto = LocalContext.current
    val abrir by rememberUpdatedState(onAbrir)
    // Vindo de "Ver no mapa", começa na repetidora em vez da posição do usuário.
    var centrado by remember { mutableStateOf(foco != null) }

    val mapa = remember {
        MapView(contexto).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            if (foco != null) {
                controller.setZoom(13.0)
                controller.setCenter(GeoPoint(foco.lat, foco.lon))
            } else {
                controller.setZoom(4.5)
                controller.setCenter(GeoPoint(-14.5, -51.0)) // centro do Brasil
            }
        }
    }
    val minhaPosicao = remember(temPermissao) {
        if (!temPermissao) null
        else MyLocationNewOverlay(GpsMyLocationProvider(contexto), mapa).apply { enableMyLocation() }
    }

    DisposableEffect(mapa) {
        mapa.onResume()
        onDispose { mapa.onPause(); mapa.onDetach() }
    }

    LaunchedEffect(posicao != null) {
        if (posicao != null && !centrado) {
            mapa.controller.setZoom(10.0)
            mapa.controller.setCenter(GeoPoint(posicao.lat, posicao.lon))
            centrado = true
        }
    }

    LaunchedEffect(resultados, minhaPosicao, favoritas, foco) {
        mapa.overlays.clear()
        minhaPosicao?.let { mapa.overlays.add(it) }
        // A repetidora em foco aparece mesmo que o filtro a esconda.
        val agora = java.time.Instant.now()
        val todas = resultados.map { it.repetidora to it.confianca }.let { l ->
            if (foco != null && l.none { it.first.chave == foco.chave }) l + (foco to Confiabilidade.calcular(foco, agora)) else l
        }
        var marcadorFoco: Marker? = null
        todas.forEach { (r, conf) ->
            val selo = conf.selo
            val m = Marker(mapa).apply {
                position = GeoPoint(r.lat, r.lon)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                val sinal = when (selo) { Selo.CONFIRMADA -> "✔ "; Selo.PROVAVELMENTE_FORA -> "✖ "; Selo.SEM_RECENTE -> "? "; else -> "" }
                title = (if (r.chave in favoritas) "★ " else "") + sinal + r.indicativo
                snippet = "${formatarMhz(r.escuta)} MHz ${formatarShift(r.shift)} · ${r.cidade}-${r.uf}" +
                    if (selo == Selo.PROVAVELMENTE_FORA) " · provavelmente fora" else ""
                // Cor: fora do ar vermelho e esmaecido, no ar verde, favorita amarela.
                val cor = when {
                    selo == Selo.PROVAVELMENTE_FORA -> 0xFFE5484D.toInt()
                    selo == Selo.CONFIRMADA -> 0xFF3FB950.toInt()
                    r.chave in favoritas -> 0xFFF5C400.toInt()
                    else -> null
                }
                cor?.let { c -> icone(contexto, c)?.let { icon = it } }
                if (selo == Selo.PROVAVELMENTE_FORA) alpha = 0.45f
                setOnMarkerClickListener { _, _ -> abrir(r); true }
            }
            if (foco != null && r.chave == foco.chave) marcadorFoco = m
            mapa.overlays.add(m)
        }
        marcadorFoco?.showInfoWindow()
        mapa.invalidate()
    }

    AndroidView(factory = { mapa }, modifier = Modifier.fillMaxSize())
}

private fun icone(contexto: android.content.Context, cor: Int): android.graphics.drawable.Drawable? =
    androidx.core.content.ContextCompat.getDrawable(contexto, org.osmdroid.library.R.drawable.marker_default)
        ?.mutate()?.apply { setTint(cor) }
