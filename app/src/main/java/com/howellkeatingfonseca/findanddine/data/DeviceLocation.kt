package com.howellkeatingfonseca.findanddine.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

// How long to wait for a fresh location before using the last known one
private const val LOCATION_TIMEOUT_MS = 15000L

// The permissions the app asks for. Fine = exact location, coarse = approximate location.
val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION
)

// True if the user allowed at least one of the location permissions
fun hasLocationPermission(context: Context): Boolean =
    LOCATION_PERMISSIONS.any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

// Gets where the device is right now, or null if there is no permission or no location
// (location turned off, no signal, etc.)
@SuppressLint("MissingPermission") // The permission is checked on the first line
suspend fun getDeviceLocation(context: Context): LatLng? {
    if (!hasLocationPermission(context)) return null

    val client = LocationServices.getFusedLocationProviderClient(context)
    return try {
        // Ask for a fresh location first (but don't wait forever), then fall back to the
        // last one Android remembers
        val location = withTimeoutOrNull(LOCATION_TIMEOUT_MS.milliseconds) {
            client
                .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token)
                .await()
        } ?: client.lastLocation.await()
        location?.let { LatLng(it.latitude, it.longitude) }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }
}
