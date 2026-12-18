package com.developbettersolutions.miqaat.sensors

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import kotlin.math.abs

/**
 * A true-north compass heading from the device's rotation vector.
 *
 * `TYPE_ROTATION_VECTOR` fuses the accelerometer, magnetometer and gyroscope into
 * a device orientation, from which we read the azimuth. That azimuth is relative
 * to **magnetic** north, so we add [GeomagneticField.getDeclination] (computed
 * for the user's location) to turn it into a **true**-north bearing, matching the
 * geographic [com.developbettersolutions.miqaat.prayer.Qibla] bearing and the
 * true heading iOS gets from CoreLocation.
 *
 * Two smoothing passes keep the needle calm:
 *  - a low-pass filter on the shortest angular delta (so it settles instead of
 *    jittering), and
 *  - a 1 degree change gate before anything is emitted upstream.
 *
 * The heading is pushed out through [onHeading]; on dispose (tab switch, leaving
 * the screen) the listener is unregistered and `onHeading(null)` clears the
 * shared state so no other tab shows a stale heading.
 */
private const val SMOOTHING_ALPHA = 0.18f
private const val EMIT_THRESHOLD_DEG = 1f

/** Normalise an angle to 0..360. */
private fun norm360(deg: Float): Float = ((deg % 360f) + 360f) % 360f

/** Shortest signed difference `to - from`, in -180..180. */
private fun shortestDelta(from: Float, to: Float): Float {
    var d = (to - from) % 360f
    if (d > 180f) d -= 360f
    if (d < -180f) d += 360f
    return d
}

/**
 * Registers a rotation-vector listener for as long as this composable is in the
 * composition and feeds the smoothed true-north heading to [onHeading]. Pass the
 * user's [latitude]/[longitude] so the magnetic declination is correct; the
 * listener re-registers when they change. Emits `null` on dispose.
 */
@Composable
fun HeadingSource(
    latitude: Double,
    longitude: Double,
    onHeading: (Float?) -> Unit,
) {
    val context = LocalContext.current
    val currentOnHeading = rememberUpdatedState(onHeading)

    DisposableEffect(context, latitude, longitude) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager?
        val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

        if (sensorManager == null || rotationSensor == null) {
            // No usable sensor (e.g. a device without a magnetometer): report no
            // heading so the compass shows its "move your phone" fallback.
            currentOnHeading.value(null)
            return@DisposableEffect onDispose { }
        }

        val declination = GeomagneticField(
            latitude.toFloat(),
            longitude.toFloat(),
            0f,
            System.currentTimeMillis(),
        ).declination

        val listener = object : SensorEventListener {
            private val rotationMatrix = FloatArray(9)
            private val orientation = FloatArray(3)
            private var smoothed: Float? = null
            private var lastEmitted: Float? = null

            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type != Sensor.TYPE_ROTATION_VECTOR) return

                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientation)

                val magneticAzimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
                val trueHeading = norm360(magneticAzimuth + declination)

                // Low-pass along the shortest arc so wrap-around at 360/0 is smooth.
                val previous = smoothed
                val next = if (previous == null) {
                    trueHeading
                } else {
                    norm360(previous + SMOOTHING_ALPHA * shortestDelta(previous, trueHeading))
                }
                smoothed = next

                val emitted = lastEmitted
                if (emitted == null || abs(shortestDelta(emitted, next)) >= EMIT_THRESHOLD_DEG) {
                    lastEmitted = next
                    currentOnHeading.value(next)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) { /* no-op */ }
        }

        sensorManager.registerListener(
            listener,
            rotationSensor,
            SensorManager.SENSOR_DELAY_GAME,
        )

        onDispose {
            sensorManager.unregisterListener(listener)
            currentOnHeading.value(null)
        }
    }
}
