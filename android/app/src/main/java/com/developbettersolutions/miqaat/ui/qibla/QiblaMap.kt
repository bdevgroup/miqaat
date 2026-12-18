package com.developbettersolutions.miqaat.ui.qibla

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.developbettersolutions.miqaat.BuildConfig
import com.developbettersolutions.miqaat.i18n.tr
import com.developbettersolutions.miqaat.prayer.Qibla
import com.developbettersolutions.miqaat.ui.theme.Muted
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.Dash
import com.google.android.gms.maps.model.Gap
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState
import androidx.compose.ui.graphics.Color as ComposeColor

/**
 * The Qibla map: the user and the Kaaba as markers with a great-circle (geodesic)
 * amber line between them, mirroring the iOS `QiblaMapView`. The bearing and
 * distance shown in the readout are the same figures as the compass.
 *
 * Google Maps needs an API key; when none is configured at build time
 * ([BuildConfig.HAS_MAPS_KEY] is false) the live map is replaced by a short note
 * so the tab still works, with the compass as the always-available mode.
 */
@Composable
fun QiblaMap(
    locationName: String,
    latitude: Double,
    longitude: Double,
    qibla: Qibla,
    modifier: Modifier = Modifier,
) {
    if (!BuildConfig.HAS_MAPS_KEY) {
        MapUnavailableNote(modifier)
        return
    }

    val user = remember(latitude, longitude) { LatLng(latitude, longitude) }
    val makkah = remember { LatLng(Qibla.MAKKAH_LAT, Qibla.MAKKAH_LNG) }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(user, 4.2f)
    }
    val userMarker = rememberMarkerState(position = user)
    val makkahMarker = rememberMarkerState(position = makkah)

    val youLabel = tr("qibla.you")
    val makkahLabel = tr("qibla.makkah")

    Box(modifier = modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = remember {
                MapProperties(
                    mapType = MapType.NORMAL,
                    mapStyleOptions = MapStyleOptions(DARK_MAP_STYLE),
                )
            },
            uiSettings = remember {
                MapUiSettings(
                    compassEnabled = false,
                    zoomControlsEnabled = false,
                    mapToolbarEnabled = false,
                    tiltGesturesEnabled = false,
                )
            },
        ) {
            Marker(state = userMarker, title = youLabel)
            Marker(state = makkahMarker, title = makkahLabel)
            Polyline(
                points = listOf(user, makkah),
                geodesic = true,
                color = QIBLA_LINE,
                width = 10f,
                pattern = listOf(Dash(30f), Gap(18f)),
            )
        }
    }
}

@Composable
private fun MapUnavailableNote(modifier: Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = tr("qibla.map_needs_key"),
                color = Muted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Brand amber (`Theme.primary`, HSL 33 51% 62%), matching the iOS geodesic line. */
private val QIBLA_LINE = ComposeColor.hsl(33f, 0.51f, 0.62f)

/**
 * A compact dark map style so the map reads on the app's warm near-black UI
 * rather than the default bright Google basemap.
 */
private const val DARK_MAP_STYLE = """
[
  {"elementType":"geometry","stylers":[{"color":"#1b1a17"}]},
  {"elementType":"labels.text.fill","stylers":[{"color":"#9a9284"}]},
  {"elementType":"labels.text.stroke","stylers":[{"color":"#14130f"}]},
  {"featureType":"administrative","elementType":"geometry","stylers":[{"color":"#2a2822"}]},
  {"featureType":"poi","stylers":[{"visibility":"off"}]},
  {"featureType":"road","elementType":"geometry","stylers":[{"color":"#2a2822"}]},
  {"featureType":"road","elementType":"labels","stylers":[{"visibility":"off"}]},
  {"featureType":"transit","stylers":[{"visibility":"off"}]},
  {"featureType":"water","elementType":"geometry","stylers":[{"color":"#0e0d0b"}]}
]
"""
