package com.developbettersolutions.miqaat.ui.qibla

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developbettersolutions.miqaat.i18n.tr
import com.developbettersolutions.miqaat.sensors.HeadingSource
import com.developbettersolutions.miqaat.ui.theme.Background
import com.developbettersolutions.miqaat.ui.theme.Border
import com.developbettersolutions.miqaat.ui.theme.Card
import com.developbettersolutions.miqaat.ui.theme.Ink
import com.developbettersolutions.miqaat.ui.theme.Muted
import com.developbettersolutions.miqaat.ui.theme.Primary
import com.developbettersolutions.miqaat.ui.theme.Secondary
import com.developbettersolutions.miqaat.vm.MiqaatUiState
import com.developbettersolutions.miqaat.vm.MiqaatViewModel
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class QiblaMode { COMPASS, MAP }

// Hysteresis thresholds mirroring the iOS AR controller: lock in within 6 degrees
// of the Qibla, release only once past 12 degrees, so the "aligned" state does
// not flicker around the boundary.
private const val LOCK_THRESHOLD = 6f
private const val RELEASE_THRESHOLD = 12f

/**
 * The Qibla tab: a live compass rose that tracks the device heading and points to
 * the Kaaba, with a turn-left/turn-right heads-up guide and a haptic lock when
 * the phone faces the Qibla, plus a map mode with the great-circle line. Camera
 * AR is deferred; the compass is the default and always-available mode.
 *
 * The sensor heading is fed into the shared view model via [MiqaatViewModel.setHeading]
 * (and cleared when the compass leaves the composition), so the heading lives in
 * one place for the whole app.
 */
@Composable
fun QiblaScreen(vm: MiqaatViewModel, state: MiqaatUiState) {
    var mode by remember { mutableStateOf(QiblaMode.COMPASS) }
    val qibla = state.qibla

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Header(
                locationName = state.location.name,
                mode = mode,
                onSelectMode = { mode = it },
            )

            Box(modifier = Modifier.fillMaxSize()) {
                Crossfade(targetState = mode, label = "qibla-mode") { current ->
                    when (current) {
                        QiblaMode.COMPASS -> CompassContent(vm = vm, state = state)
                        QiblaMode.MAP -> QiblaMap(
                            locationName = state.location.name,
                            latitude = state.location.latitude,
                            longitude = state.location.longitude,
                            qibla = qibla,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                QiblaReadout(
                    bearing = qibla.bearing,
                    distanceKm = qibla.distanceKm,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                )
            }
        }
    }
}

@Composable
private fun Header(
    locationName: String,
    mode: QiblaMode,
    onSelectMode: (QiblaMode) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = tr("qibla.title").uppercase(),
            color = Ink,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 3.sp,
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = locationName,
            color = Muted,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f),
        )
        ModeToggle(mode = mode, onSelectMode = onSelectMode)
    }
}

@Composable
private fun ModeToggle(mode: QiblaMode, onSelectMode: (QiblaMode) -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Secondary)
            .padding(2.dp),
    ) {
        ToggleChip(
            label = tr("qibla.show_compass"),
            selected = mode == QiblaMode.COMPASS,
            onClick = { onSelectMode(QiblaMode.COMPASS) },
        )
        ToggleChip(
            label = tr("qibla.show_map"),
            selected = mode == QiblaMode.MAP,
            onClick = { onSelectMode(QiblaMode.MAP) },
        )
    }
}

@Composable
private fun ToggleChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        color = if (selected) Color.Black.copy(alpha = 0.85f) else Muted,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) Primary else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    )
}

@Composable
private fun CompassContent(vm: MiqaatViewModel, state: MiqaatUiState) {
    val context = LocalContext.current
    val heading = state.heading
    val bearing = state.qibla.bearing.toFloat()

    // Feed the sensor heading into the shared view model while the compass is on
    // screen; HeadingSource clears it (setHeading(null)) on dispose.
    HeadingSource(
        latitude = state.location.latitude,
        longitude = state.location.longitude,
        onHeading = vm::setHeading,
    )

    val offset = heading?.let { shortestDelta(it, bearing) }

    var lockedIn by remember { mutableStateOf(false) }
    LaunchedEffect(offset) {
        val magnitude = offset?.let { abs(it) } ?: return@LaunchedEffect
        if (!lockedIn && magnitude <= LOCK_THRESHOLD) {
            lockedIn = true
            vibrateLock(context)
        } else if (lockedIn && magnitude > RELEASE_THRESHOLD) {
            lockedIn = false
        }
    }
    val aligned = lockedIn && offset != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        HudStatus(heading = heading, offset = offset, aligned = aligned)
        Spacer(Modifier.height(28.dp))
        CompassRose(
            heading = heading,
            qiblaBearing = state.qibla.bearing,
            aligned = aligned,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        // Leave room for the readout card pinned to the bottom.
        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun HudStatus(heading: Float?, offset: Float?, aligned: Boolean) {
    val text = when {
        heading == null || offset == null -> tr("qibla.ar.calibrating")
        aligned -> tr("qibla.ar.aligned")
        offset >= 0f -> "${tr("qibla.ar.turn_right")} ${abs(offset).roundToInt()}°"
        else -> "${tr("qibla.ar.turn_left")} ${abs(offset).roundToInt()}°"
    }
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (aligned) Primary else Secondary)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            color = if (aligned) Color.Black.copy(alpha = 0.85f) else Ink,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun QiblaReadout(bearing: Double, distanceKm: Double, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Card)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Metric(value = "%.1f°".format(bearing), label = tr("qibla.from_north").uppercase())
        Spacer(Modifier.width(16.dp))
        Box(
            Modifier
                .height(34.dp)
                .width(1.dp)
                .background(Border),
        )
        Spacer(Modifier.width(16.dp))
        Metric(
            value = "${distanceKm.roundToInt()} km",
            label = tr("qibla.to_makkah").uppercase(),
        )
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            Text(tr("qibla.great_circle"), color = Ink, fontSize = 12.sp)
            Text(tr("qibla.to_kaaba"), color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun Metric(value: String, label: String) {
    Column {
        Text(value, color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Medium)
        Text(label, color = Muted, fontSize = 9.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Shortest signed difference `to - from`, normalised to -180..180. */
private fun shortestDelta(from: Float, to: Float): Float {
    var d = (to - from) % 360f
    if (d > 180f) d -= 360f
    if (d < -180f) d += 360f
    return d
}

/** A single short tick, mirroring the iOS success haptic on lock-in. */
private fun vibrateLock(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    } ?: return
    if (!vibrator.hasVibrator()) return
    vibrator.vibrate(VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE))
}
