package com.developbettersolutions.miqaat.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location as AndroidLocation
import androidx.annotation.RequiresPermission
import androidx.core.content.ContextCompat
import com.developbettersolutions.miqaat.service.Location
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.time.ZoneId
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Resolves the device position with the fused location provider and remembers
 * the last result. Falls back to the saved location, then to [Location.DEFAULT],
 * so prayer times always render even before a fix or permission grant.
 *
 * Time zone for a device fix is the phone's current zone ([ZoneId.systemDefault]),
 * which is correct when the user is physically at that location.
 */
class LocationRepository(context: Context) {

    private val appContext = context.applicationContext
    private val fused = LocationServices.getFusedLocationProviderClient(appContext)
    private val saved = SavedLocationStore(appContext)

    /** Immediate best guess: the saved location, or the default (Makkah). */
    fun lastKnownOrDefault(): Location = saved.load() ?: Location.DEFAULT

    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * A fresh device fix mapped to a [Location], saved for next launch. Returns
     * null if permission is missing or no fix is available. Requires a location
     * permission to already be granted (check with [hasLocationPermission]).
     */
    @RequiresPermission(anyOf = [Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION])
    suspend fun currentDeviceLocation(): Location? {
        if (!hasLocationPermission()) return null
        val cts = CancellationTokenSource()
        val fix: AndroidLocation = suspendCancellableCoroutine { cont ->
            fused.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                .addOnSuccessListener { cont.resume(it) }
                .addOnFailureListener { cont.resume(null) }
            cont.invokeOnCancellation { cts.cancel() }
        } ?: return null

        val location = Location(
            name = "Current location",
            latitude = fix.latitude,
            longitude = fix.longitude,
            zoneId = ZoneId.systemDefault().id,
        )
        saved.save(location)
        return location
    }
}
