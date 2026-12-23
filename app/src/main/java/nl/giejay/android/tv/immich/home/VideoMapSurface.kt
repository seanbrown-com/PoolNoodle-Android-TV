package nl.giejay.android.tv.immich.home

import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

/** MapLibre fetches the configured style independently of the authenticated PoolNoodle API. */
@Composable
internal fun VideoMapSurface(style: String, position: MapPosition, onFailure: () -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    val view = remember(context, owner, style) {
        MapLibre.getInstance(context.applicationContext)
        val options = MapLibreMapOptions.createFromAttributes(context)
            .textureMode(true).compassEnabled(false).attributionGravity(Gravity.BOTTOM or Gravity.START)
            .rotateGesturesEnabled(false).tiltGesturesEnabled(false).scrollGesturesEnabled(false)
            .zoomGesturesEnabled(false)
        MapView(context, options).apply {
            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
            onCreate(null)
            isFocusable = false
        }
    }
    DisposableEffect(view) {
        val observer = object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) = view.onStart()
            override fun onResume(owner: LifecycleOwner) = view.onResume()
            override fun onPause(owner: LifecycleOwner) = view.onPause()
            override fun onStop(owner: LifecycleOwner) = view.onStop()
        }
        owner.lifecycle.addObserver(observer)
        view.addOnDidFailLoadingMapListener { onFailure() }
        view.getMapAsync { ready ->
            map = ready
            ready.setStyle(Style.Builder().fromUri(style))
        }
        onDispose {
            owner.lifecycle.removeObserver(observer)
            if (owner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) view.onPause()
            if (owner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) view.onStop()
            view.onDestroy()
            map = null
        }
    }
    // MapLibre enables native focus again when its style loads. Keep keyboard focus on the
    // Compose overlay so arrows never pan the base map independently of the recording pins.
    AndroidView(
        factory = {
            FrameLayout(it).apply {
                descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                addView(view, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            }
        },
        modifier = Modifier.fillMaxSize(),
    ) {
        val point = position.center
        map?.cameraPosition = CameraPosition.Builder()
            .target(LatLng(point.latitude, point.longitude))
            .zoom(position.zoom.toDouble()).build()
    }
}
