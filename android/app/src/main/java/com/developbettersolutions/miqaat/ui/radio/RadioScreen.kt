package com.developbettersolutions.miqaat.ui.radio

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developbettersolutions.miqaat.audio.RadioCatalog
import com.developbettersolutions.miqaat.audio.RadioController
import com.developbettersolutions.miqaat.audio.RadioStation
import com.developbettersolutions.miqaat.audio.RadioStore
import com.developbettersolutions.miqaat.i18n.LocalAppLang
import com.developbettersolutions.miqaat.i18n.tr
import com.developbettersolutions.miqaat.ui.components.SectionLabel
import com.developbettersolutions.miqaat.ui.theme.Border
import com.developbettersolutions.miqaat.ui.theme.Card
import com.developbettersolutions.miqaat.ui.theme.Ink
import com.developbettersolutions.miqaat.ui.theme.Muted
import com.developbettersolutions.miqaat.ui.theme.Primary
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.launch

/**
 * Live-radio tab: a list of long-running Qur'an streams. Tapping a stream
 * station plays it in-app with background playback via a MediaSessionService
 * (lock-screen / notification controls); tap again to stop. The external-only
 * station (Assadissa) opens in the system browser, since its stream is
 * WAF/HLS-protected. Passive listening only; never fired at prayer time.
 */
@Composable
fun RadioScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val controller = remember { RadioController(context) }
    val store = remember { RadioStore(context) }

    DisposableEffect(controller) {
        controller.connect()
        onDispose { controller.release() }
    }

    val radio by controller.state.collectAsState()
    val selectedId by store.selectedId.collectAsState(initial = RadioCatalog.DEFAULT_ID)

    fun select(station: RadioStation) {
        scope.launch { store.setSelectedId(station.id) }
        val external = station.externalUrl
        if (external != null) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(external))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        } else {
            controller.toggle(station)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel(tr("radio.title"))
            Spacer(Modifier.weight(1f))
            if (radio.isPlaying) LivePill()
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            RadioCatalog.stations.forEach { station ->
                StationRow(
                    station = station,
                    active = radio.stationId == station.id,
                    buffering = radio.stationId == station.id && radio.isBuffering,
                    playing = radio.stationId == station.id && radio.isPlaying,
                    errored = radio.errorStationId == station.id,
                    selected = selectedId == station.id,
                    onClick = { select(station) },
                )
            }
        }

        val selected = RadioCatalog.station(selectedId)
        val noteKey = if (selected?.isExternal == true) "radio.note.external" else "radio.note"
        Text(
            text = tr(noteKey),
            color = Muted,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
    }
}

@Composable
private fun StationRow(
    station: RadioStation,
    active: Boolean,
    buffering: Boolean,
    playing: Boolean,
    errored: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val lang = LocalAppLang.current
    val strokeColor = if (active || selected) Primary.copy(alpha = 0.5f) else Border
    val fillColor = if (active) Primary.copy(alpha = 0.12f) else Card

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(fillColor)
            .border(1.dp, strokeColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(30.dp), contentAlignment = Alignment.Center) {
                ControlIcon(station = station, buffering = buffering, playing = playing)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = station.name(lang),
                    color = Ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                )
                val who = station.who(lang)
                if (who.isNotEmpty()) {
                    Text(text = who, color = Muted, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.width(8.dp))
            if (station.isExternal) {
                Icon(
                    imageVector = Icons.Filled.OpenInNew,
                    contentDescription = tr("radio.open_external"),
                    tint = Muted,
                    modifier = Modifier.size(16.dp),
                )
            } else if (playing) {
                LivePill()
            }
        }
        if (errored) {
            Spacer(Modifier.size(6.dp))
            Text(
                text = tr("content.retry"),
                color = Primary,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun ControlIcon(station: RadioStation, buffering: Boolean, playing: Boolean) {
    val icon: ImageVector = when {
        station.isExternal -> Icons.Filled.OpenInNew
        playing -> Icons.Filled.Stop
        else -> Icons.Filled.PlayArrow
    }
    if (buffering) {
        CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            color = Primary,
            strokeWidth = 2.dp,
        )
    } else {
        Icon(
            imageVector = icon,
            contentDescription = when {
                station.isExternal -> tr("radio.open_external")
                playing -> tr("ui.stop")
                else -> tr("ui.play")
            },
            tint = Primary,
            modifier = Modifier.size(26.dp),
        )
    }
}

@Composable
private fun LivePill() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(Primary),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = tr("radio.live").uppercase(),
            color = Primary,
            fontSize = 9.sp,
            letterSpacing = 1.5.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
        )
    }
}
