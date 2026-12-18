package com.example.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.data.model.LocationSnapshot
import com.example.data.model.LocationStatus
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume

data class ReverseGeocodeResult(
    val locationName: String? = null,
    val city: String? = null,
    val state: String? = null,
    val country: String? = null
)

class LocationService(private val context: Context) {

    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun observeLocationUpdates(reverseGeocodeEnabled: Boolean): Flow<LocationStatus> = callbackFlow {
        if (!hasLocationPermission()) {
            trySend(LocationStatus.PermissionRequired)
            close()
            return@callbackFlow
        }

        trySend(LocationStatus.Searching)

        val isFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val request = LocationRequest.Builder(
            if (isFine) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            4000L
        ).setMinUpdateIntervalMillis(2000L)
            .setMinUpdateDistanceMeters(2f)
            .build()

        var lastGeocodedLat: Double? = null
        var lastGeocodedLon: Double? = null
        var lastGeocode: ReverseGeocodeResult? = null

        val callback = object : LocationCallback() {
            override fun onLocationAvailability(availability: com.google.android.gms.location.LocationAvailability) {
                if (!hasLocationPermission()) {
                    trySend(LocationStatus.PermissionRequired)
                } else if (!availability.isLocationAvailable) {
                    trySend(LocationStatus.Unavailable)
                }
            }

            override fun onLocationResult(result: LocationResult) {
                if (!hasLocationPermission()) {
                    trySend(LocationStatus.PermissionRequired)
                    return
                }
                val loc = result.lastLocation ?: return
                val ageMs = System.currentTimeMillis() - loc.time
                val isFresh = ageMs < FRESHNESS_THRESHOLD_MS

                val needsGeocode = reverseGeocodeEnabled && (
                    lastGeocodedLat == null ||
                        lastGeocodedLon == null ||
                        distanceMeters(lastGeocodedLat!!, lastGeocodedLon!!, loc.latitude, loc.longitude) > 40f
                    )

                val currentGeo = if (!needsGeocode) lastGeocode else null
                val snapshot = loc.toSnapshot(currentGeo, isFresh)
                trySend(LocationStatus.Locked(snapshot))
            }
        }

        // Attempt immediate current fix without attaching stale coordinates silently
        val cts = CancellationTokenSource()
        runCatching {
            fusedClient.getCurrentLocation(
                if (isFine) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                cts.token
            ).addOnSuccessListener { loc ->
                if (loc != null) {
                    val ageMs = System.currentTimeMillis() - loc.time
                    val isFresh = ageMs < FRESHNESS_THRESHOLD_MS
                    if (isFresh) {
                        trySend(LocationStatus.Locked(loc.toSnapshot(lastGeocode, true)))
                    }
                }
            }.addOnFailureListener {
                trySend(LocationStatus.Unavailable)
            }
        }.onFailure {
            trySend(LocationStatus.Unavailable)
        }

        runCatching {
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        }.onFailure {
            trySend(LocationStatus.Unavailable)
        }

        awaitClose {
            cts.cancel()
            runCatching { fusedClient.removeLocationUpdates(callback) }
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun getFreshLocation(reverseGeocodeEnabled: Boolean): LocationSnapshot? {
        if (!hasLocationPermission()) return null
        val isFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val location = suspendCancellableCoroutine<Location?> { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }
            runCatching {
                fusedClient.getCurrentLocation(
                    if (isFine) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                    cts.token
                ).addOnSuccessListener { loc ->
                    if (cont.isActive) cont.resume(loc)
                }.addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
            }.onFailure {
                if (cont.isActive) cont.resume(null)
            }
        } ?: return null

        // Reject stale fixes (> 2 minutes old) rather than silently attaching stale coordinates
        val ageMs = System.currentTimeMillis() - location.time
        val isFresh = location.time <= 0L || ageMs < FRESHNESS_THRESHOLD_MS
        if (!isFresh) return null

        val geocode = if (reverseGeocodeEnabled) {
            reverseGeocode(location.latitude, location.longitude)
        } else {
            null
        }
        return location.toSnapshot(geocode, isFresh = true)
    }

    suspend fun reverseGeocode(latitude: Double, longitude: Double): ReverseGeocodeResult? =
        withContext(Dispatchers.IO) {
            if (!Geocoder.isPresent()) return@withContext null
            val geocoder = Geocoder(context, Locale.getDefault())
            val address: Address? = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(latitude, longitude, 1) { addresses ->
                            if (cont.isActive) cont.resume(addresses.firstOrNull())
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
                }
            }.getOrNull()

            address?.let {
                val area = listOfNotNull(
                    it.featureName?.takeIf { f -> f != it.subThoroughfare && f.length > 2 },
                    it.subLocality,
                    it.locality
                ).firstOrNull()
                ReverseGeocodeResult(
                    locationName = area ?: it.thoroughfare ?: it.locality,
                    city = it.locality ?: it.subAdminArea,
                    state = it.adminArea,
                    country = it.countryName
                )
            }
        }

    private fun Location.toSnapshot(
        geo: ReverseGeocodeResult?,
        isFresh: Boolean
    ): LocationSnapshot = LocationSnapshot(
        latitude = latitude,
        longitude = longitude,
        altitudeMeters = if (hasAltitude()) altitude else null,
        accuracyMeters = if (hasAccuracy()) accuracy else null,
        timestampMillis = if (time > 0L) time else System.currentTimeMillis(),
        timeZoneId = TimeZone.getDefault().id,
        locationName = geo?.locationName,
        city = geo?.city,
        state = geo?.state,
        country = geo?.country,
        isFresh = isFresh
    )

    private fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val result = FloatArray(1)
        Location.distanceBetween(lat1, lon1, lat2, lon2, result)
        return result[0]
    }

    companion object {
        private const val FRESHNESS_THRESHOLD_MS = 120_000L
    }
}
