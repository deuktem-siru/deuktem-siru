package com.example.deuktemsiru_buyer.presentation.view.map

import android.Manifest
import android.annotation.SuppressLint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.deuktemsiru.common.ui.SiruCategoryChipRow
import com.deuktemsiru.common.ui.SiruSearchBar
import com.deuktemsiru.common.ui.SiruTheme
import com.example.deuktemsiru_buyer.R
import com.example.deuktemsiru_buyer.domain.model.Result
import com.example.deuktemsiru_buyer.domain.model.Store
import com.example.deuktemsiru_buyer.domain.model.filterStores
import com.example.deuktemsiru_buyer.domain.model.storeCategoryFilters
import com.example.deuktemsiru_buyer.data.repository.RemoteStoreRepository
import com.example.deuktemsiru_buyer.presentation.widget.MapStoreMiniCard
import com.example.deuktemsiru_buyer.presentation.widget.rememberMapViewWithLifecycle
import com.example.deuktemsiru_buyer.util.getCurrentLocation
import com.example.deuktemsiru_buyer.util.hasLocationPermission
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MarkerOptions
import kotlinx.coroutines.launch

private val SIHEUNG = LatLng(37.3799, 126.8031)

@SuppressLint("MissingPermission")
@Composable
fun MapScreen(
    storeRepository: RemoteStoreRepository,
    onStoreClick: (Long) -> Unit,
) {
    val context = LocalContext.current
    val palette = SiruTheme.palette
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val mapView = rememberMapViewWithLifecycle()

    var googleMap by remember { mutableStateOf<GoogleMap?>(null) }
    var loadedStores by remember { mutableStateOf<List<Store>>(emptyList()) }
    var selectedCategory by remember { mutableStateOf("전체") }
    var searchQuery by remember { mutableStateOf("") }

    val filteredStores = remember(loadedStores, selectedCategory, searchQuery) {
        loadedStores.filterStores(selectedCategory, searchQuery.trim())
    }

    fun moveToCurrentLocation() {
        context.getCurrentLocation { location ->
            googleMap?.animateCamera(
                CameraUpdateFactory.newLatLngZoom(LatLng(location.latitude, location.longitude), 15f),
            )
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            if (context.hasLocationPermission) googleMap?.isMyLocationEnabled = true
            moveToCurrentLocation()
        } else {
            scope.launch { snackbarHostState.showSnackbar("위치 권한이 필요합니다.") }
        }
    }

    LaunchedEffect(Unit) {
        if (!context.hasLocationPermission) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            )
        }
        when (val result = storeRepository.getStores()) {
            is Result.Success -> loadedStores = result.data
            is Result.Error -> snackbarHostState.showSnackbar("지도 매장 정보를 불러오지 못했어요.")
        }
    }

    LaunchedEffect(googleMap, filteredStores) {
        val map = googleMap ?: return@LaunchedEffect
        val validStores = filteredStores.filter { it.latitude != 0.0 && it.longitude != 0.0 }
        map.clear()
        if (validStores.isEmpty()) return@LaunchedEffect

        val boundsBuilder = LatLngBounds.builder()
        validStores.forEach { store ->
            val position = LatLng(store.latitude, store.longitude)
            val marker = map.addMarker(
                MarkerOptions()
                    .position(position)
                    .title(store.name)
                    .snippet("${store.discountRate}% ${"%.0f원".format(store.discountedPrice.toFloat())}"),
            )
            marker?.tag = store.id
            boundsBuilder.include(position)
        }
        runCatching {
            map.animateCamera(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 96))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        AndroidView(
            factory = {
                mapView.apply {
                    getMapAsync { map ->
                        googleMap = map
                        map.uiSettings.isMyLocationButtonEnabled = false
                        map.uiSettings.isZoomControlsEnabled = false
                        map.moveCamera(CameraUpdateFactory.newLatLngZoom(SIHEUNG, 12f))
                        map.setOnInfoWindowClickListener { marker ->
                            (marker.tag as? Long)?.let(onStoreClick)
                        }
                        if (context.hasLocationPermission) {
                            map.isMyLocationEnabled = true
                            moveToCurrentLocation()
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            SiruSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = stringResource(R.string.map_search_hint),
            )
            Spacer(modifier = Modifier.height(10.dp))
            SiruCategoryChipRow(
                categories = storeCategoryFilters,
                selectedCategory = selectedCategory,
                onSelect = { selectedCategory = it },
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SmallFloatingActionButton(
                onClick = { googleMap?.animateCamera(CameraUpdateFactory.zoomIn()) },
                shape = CircleShape,
                containerColor = palette.card,
                contentColor = palette.text,
            ) {
                Icon(Icons.Default.Add, contentDescription = "확대", modifier = Modifier.size(20.dp))
            }
            SmallFloatingActionButton(
                onClick = { googleMap?.animateCamera(CameraUpdateFactory.zoomOut()) },
                shape = CircleShape,
                containerColor = palette.card,
                contentColor = palette.text,
            ) {
                Icon(Icons.Default.Remove, contentDescription = "축소", modifier = Modifier.size(20.dp))
            }
            SmallFloatingActionButton(
                onClick = { moveToCurrentLocation() },
                shape = CircleShape,
                containerColor = palette.card,
                contentColor = palette.primary,
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = "내 위치", modifier = Modifier.size(20.dp))
            }
        }

        if (filteredStores.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = 108.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(filteredStores, key = { it.id }) { store ->
                    MapStoreMiniCard(
                        store = store,
                        onClick = { onStoreClick(store.id) },
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 108.dp),
        )
    }
}
