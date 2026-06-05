package com.example.deuktemsiru_buyer.presentation.view.route

import android.annotation.SuppressLint
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.deuktemsiru.common.ui.SiruCard
import com.deuktemsiru.common.ui.SiruTheme
import com.deuktemsiru.common.ui.SiruTopBar
import com.example.deuktemsiru_buyer.BuildConfig
import com.example.deuktemsiru_buyer.data.remote.TmapClient
import com.example.deuktemsiru_buyer.data.remote.TmapRouteRequest
import com.example.deuktemsiru_buyer.presentation.widget.rememberMapViewWithLifecycle
import com.example.deuktemsiru_buyer.util.formatDistanceMeters
import com.example.deuktemsiru_buyer.util.hasLocationPermission
import com.example.deuktemsiru_buyer.util.toast
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.PolylineOptions
import kotlinx.coroutines.launch

private data class RouteSummary(
    val destName: String,
    val distanceMeters: Int,
    val walkMinutes: Int,
)

@SuppressLint("MissingPermission")
@Composable
fun RouteMapScreen(
    destLat: Double,
    destLng: Double,
    destName: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val palette = SiruTheme.palette
    val scope = rememberCoroutineScope()
    val mapView = rememberMapViewWithLifecycle()
    val polylineColor = palette.primaryFixed.toArgb()

    var loading by remember { mutableStateOf(false) }
    var routeSummary by remember { mutableStateOf<RouteSummary?>(null) }
    var activeCallback by remember { mutableStateOf<LocationCallback?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            activeCallback?.let {
                LocationServices.getFusedLocationProviderClient(context).removeLocationUpdates(it)
            }
            activeCallback = null
        }
    }

    fun drawRoute(map: GoogleMap, startLat: Double, startLng: Double) {
        scope.launch {
            try {
                val response = TmapClient.api.getPedestrianRoute(
                    appKey = BuildConfig.TMAP_API_KEY,
                    request = TmapRouteRequest(
                        startX = startLng.toString(),
                        startY = startLat.toString(),
                        endX = destLng.toString(),
                        endY = destLat.toString(),
                        endName = destName,
                    ),
                )
                val coords = response.features
                    .filter { it.geometry.type == "LineString" }
                    .flatMap { feature ->
                        feature.geometry.coordinates.asJsonArray.map { point ->
                            val pt = point.asJsonArray
                            LatLng(pt[1].asDouble, pt[0].asDouble)
                        }
                    }
                if (coords.size >= 2) {
                    map.addPolyline(
                        PolylineOptions()
                            .addAll(coords)
                            .color(polylineColor)
                            .width(10f),
                    )
                    val boundsBuilder = LatLngBounds.Builder()
                    coords.forEach { boundsBuilder.include(it) }
                    boundsBuilder.include(LatLng(startLat, startLng))
                    map.animateCamera(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 80))

                    var totalDistance = 0
                    var totalTime = 0
                    response.features.forEach { feature ->
                        val props = feature.properties ?: return@forEach
                        if (props.has("totalDistance")) {
                            totalDistance = props.get("totalDistance").asInt
                            totalTime = props.get("totalTime").asInt
                        }
                    }
                    routeSummary = RouteSummary(
                        destName = destName,
                        distanceMeters = totalDistance,
                        walkMinutes = (totalTime / 60).coerceAtLeast(1),
                    )
                }
            } catch (_: Exception) {
                context.toast("경로를 불러오지 못했어요")
            } finally {
                loading = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        SiruTopBar(title = "길찾기", onBack = onBack)

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                factory = {
                    mapView.apply {
                        getMapAsync { map ->
                            val dest = LatLng(destLat, destLng)
                            map.addMarker(
                                MarkerOptions()
                                    .position(dest)
                                    .title(destName)
                                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE)),
                            )
                            map.moveCamera(CameraUpdateFactory.newLatLngZoom(dest, 15f))

                            if (!context.hasLocationPermission) {
                                context.toast("위치 권한이 필요합니다.")
                                return@getMapAsync
                            }
                            map.isMyLocationEnabled = true
                            map.uiSettings.isMyLocationButtonEnabled = false

                            loading = true
                            val fusedClient = LocationServices.getFusedLocationProviderClient(context)
                            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 0)
                                .setMaxUpdates(1)
                                .build()
                            val callback = object : LocationCallback() {
                                override fun onLocationResult(result: LocationResult) {
                                    val location = result.lastLocation
                                    fusedClient.removeLocationUpdates(this)
                                    activeCallback = null
                                    if (location == null) {
                                        loading = false
                                        context.toast("현재 위치를 확인하지 못했어요")
                                        return
                                    }
                                    drawRoute(map, location.latitude, location.longitude)
                                }
                            }
                            activeCallback = callback
                            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )

            if (loading) {
                CircularProgressIndicator(
                    color = palette.primary,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            routeSummary?.let { info ->
                SiruCard(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                ) {
                    Text(text = info.destName, style = MaterialTheme.typography.titleMedium, color = palette.text)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "도보 약 ${info.walkMinutes}분",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.primary,
                        )
                        Text(
                            text = formatDistanceMeters(info.distanceMeters),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSub,
                        )
                    }
                }
            }
        }
    }
}
