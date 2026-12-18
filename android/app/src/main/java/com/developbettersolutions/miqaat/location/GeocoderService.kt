package com.developbettersolutions.miqaat.location

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import com.developbettersolutions.miqaat.service.Location
import java.time.ZoneId
import java.util.Locale
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * Forward geocoding for the location picker: turn a typed place name into
 * candidate [Location]s, mirroring the iOS `GeocodingService`. Uses the platform
 * [Geocoder] (needs network and a present geocoder backend; the presets work
 * offline).
 *
 * Android addresses carry no time zone, so, like the iOS fallback, a searched
 * city uses the device's current zone. The user can still refine with a preset.
 */
class GeocoderService(context: Context) {

    private val appContext = context.applicationContext

    suspend fun search(query: String): List<Location> {
        val trimmed = query.trim()
        if (trimmed.length < 2) return emptyList()
        if (!Geocoder.isPresent()) return emptyList()
        val geocoder = Geocoder(appContext, Locale.getDefault())

        val addresses: List<Address> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                geocoder.getFromLocationName(trimmed, MAX_RESULTS) { result ->
                    if (cont.isActive) cont.resume(result)
                }
            }
        } else {
            withContext(Dispatchers.IO) {
                @Suppress("DEPRECATION")
                runCatching { geocoder.getFromLocationName(trimmed, MAX_RESULTS) }.getOrNull().orEmpty()
            }
        }

        val zone = ZoneId.systemDefault().id
        return addresses.mapNotNull { address ->
            if (!address.hasLatitude() || !address.hasLongitude()) return@mapNotNull null
            Location(
                name = displayName(address),
                latitude = address.latitude,
                longitude = address.longitude,
                zoneId = zone,
            )
        }
    }

    private fun displayName(a: Address): String =
        a.locality
            ?: a.featureName
            ?: a.subAdminArea
            ?: a.adminArea
            ?: a.countryName
            ?: "Location"

    private companion object {
        const val MAX_RESULTS = 5
    }
}
