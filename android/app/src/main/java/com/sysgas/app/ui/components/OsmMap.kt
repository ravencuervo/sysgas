package com.sysgas.app.ui.components

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.sysgas.app.BuildConfig
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.io.File

/** Un punto en el mapa. */
data class MapPin(val latitude: Double, val longitude: Double, val title: String)

/** Centro de Puno, para cuando el cliente aún no marcó su casa. */
val PunoCenter = MapPin(-15.8402, -70.0219, "Puno")

/**
 * Mapa de OpenStreetMap (no necesita clave de API). Si [onTap] no es null, tocar el mapa
 * devuelve la coordenada: así el cliente marca su casa.
 */
@Composable
fun OsmMap(
    pins: List<MapPin>,
    modifier: Modifier = Modifier,
    center: MapPin = pins.firstOrNull() ?: PunoCenter,
    zoom: Double = 16.0,
    onTap: ((latitude: Double, longitude: Double) -> Unit)? = null,
    description: String = "Mapa",
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnTap by rememberUpdatedState(onTap)

    val mapView = remember {
        configureOsmdroid(context)
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            isTilesScaledToDpi = true
            controller.setZoom(zoom)
            controller.setCenter(GeoPoint(center.latitude, center.longitude))
            overlays.add(
                MapEventsOverlay(object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                        val tap = currentOnTap ?: return false
                        tap(p.latitude, p.longitude)
                        return true
                    }

                    override fun longPressHelper(p: GeoPoint): Boolean = false
                }),
            )
        }
    }

    // El mapa sigue el ciclo de vida de la pantalla (pausa descargas al salir).
    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier.semantics { contentDescription = description },
        update = { view ->
            view.overlays.removeAll { it is Marker }
            pins.forEach { pin ->
                view.overlays.add(
                    Marker(view).apply {
                        position = GeoPoint(pin.latitude, pin.longitude)
                        title = pin.title
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    },
                )
            }
            if (onTap != null) {
                // Al marcar un punto nuevo, se centra en él.
                pins.firstOrNull()?.let { view.controller.animateTo(GeoPoint(it.latitude, it.longitude)) }
            }
            view.invalidate()
        },
    )
}

private fun configureOsmdroid(context: Context) {
    Configuration.getInstance().apply {
        // La política de OpenStreetMap exige identificar la app.
        userAgentValue = BuildConfig.APPLICATION_ID
        val base = File(context.cacheDir, "osmdroid")
        osmdroidBasePath = base
        osmdroidTileCache = File(base, "tiles")
    }
}
