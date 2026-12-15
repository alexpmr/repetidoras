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
    onAbrir: (Repetidora) -> Unit,
) {
    val contexto = LocalContext.current
    val abrir by rememberUpdatedState(onAbrir)
    var centrado by remember { mutableStateOf(false) }

    val mapa = remember {
        MapView(contexto).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(4.5)
            controller.setCenter(GeoPoint(-14.5, -51.0)) // centro do Brasil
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

    LaunchedEffect(resultados, minhaPosicao, favoritas) {
        mapa.overlays.clear()
        minhaPosicao?.let { mapa.overlays.add(it) }
        resultados.forEach { res ->
            val r = res.repetidora
            mapa.overlays.add(Marker(mapa).apply {
                position = GeoPoint(r.lat, r.lon)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                title = (if (r.chave in favoritas) "★ " else "") + r.indicativo
                snippet = "${formatarMhz(r.escuta)} MHz ${formatarShift(r.shift)} · ${r.cidade}-${r.uf}"
                if (r.chave in favoritas) {
                    // Favoritas em amarelo no mapa.
                    icone(contexto)?.let { icon = it }
                }
                setOnMarkerClickListener { _, _ -> abrir(r); true }
            })
        }
        mapa.invalidate()
    }

    AndroidView(factory = { mapa }, modifier = Modifier.fillMaxSize())
}

private fun icone(contexto: android.content.Context): android.graphics.drawable.Drawable? =
    androidx.core.content.ContextCompat.getDrawable(contexto, org.osmdroid.library.R.drawable.marker_default)
        ?.mutate()?.apply { setTint(0xFFF5C400.toInt()) }
