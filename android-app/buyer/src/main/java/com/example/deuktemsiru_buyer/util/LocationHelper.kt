package com.example.deuktemsiru_buyer.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

val Context.hasLocationPermission: Boolean
    get() = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

@SuppressLint("MissingPermission")
fun Context.getCurrentLocation(
    onMissingPermission: () -> Unit = {},
    onUnavailable: () -> Unit = {},
    onLocation: (Location) -> Unit,
) {
    if (!hasLocationPermission) {
        onMissingPermission()
        return
    }
    val fusedClient = LocationServices.getFusedLocationProviderClient(this)
    fusedClient.lastLocation
        .addOnSuccessListener { cached ->
            if (cached != null) {
                onLocation(cached)
            } else {
                fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                    .addOnSuccessListener { fresh -> fresh?.let(onLocation) ?: onUnavailable() }
                    .addOnFailureListener { onUnavailable() }
            }
        }
        .addOnFailureListener { onUnavailable() }
}
