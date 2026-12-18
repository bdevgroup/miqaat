package com.developbettersolutions.miqaat.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.WbCloudy
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.outlined.Brightness4
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developbettersolutions.miqaat.i18n.tr
import com.developbettersolutions.miqaat.model.Prayer
import com.developbettersolutions.miqaat.model.PrayerTime
import com.developbettersolutions.miqaat.ui.theme.Background
import com.developbettersolutions.miqaat.ui.theme.Border
import com.developbettersolutions.miqaat.ui.theme.Card
import com.developbettersolutions.miqaat.ui.theme.Ink
import com.developbettersolutions.miqaat.ui.theme.Muted
import com.developbettersolutions.miqaat.ui.theme.Primary
import com.developbettersolutions.miqaat.vm.MiqaatUiState
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter

private enum class MarkerState { PASSED, CURRENT, NEXT, UPCOMING }

/**
 * The day's six markers as a 3-column grid of cards, a port of the iOS
 * `PrayerGridView` / `PrayerCard`: icon, label and time with passed / current /
 * next visual states. Friday relabels Dhuhr to Jumu'ah. All data comes from
 * [MiqaatUiState]; no prayer maths here.
 */
@Composable
fun PrayerGrid(state: MiqaatUiState, modifier: Modifier = Modifier) {
    val schedule = state.schedule ?: return
    val next = state.next
    val current = schedule.current(state.now)
    val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

    Column(
        modifier = modifier.fillMaxWidth().padding(top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        schedule.times.chunked(3).forEach { rowTimes ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowTimes.forEach { time ->
                    val markerState = when {
                        time == next -> MarkerState.NEXT
                        time == current -> MarkerState.CURRENT
                        !time.time.isAfter(state.now) -> MarkerState.PASSED
                        else -> MarkerState.UPCOMING
                    }
                    PrayerCell(
                        time = time,
                        state = markerState,
                        isJumuah = isJumuah(time, state),
                        timeLabel = timeFormat.format(time.time.atZone(state.zone)),
                        modifier = Modifier.weight(1f),
                    )
                }
                // Keep the final row aligned if it is not a full three.
                repeat(3 - rowTimes.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun PrayerCell(
    time: PrayerTime,
    state: MarkerState,
    isJumuah: Boolean,
    timeLabel: String,
    modifier: Modifier = Modifier,
) {
    val isNext = state == MarkerState.NEXT
    val cellAlpha = when (state) {
        MarkerState.PASSED -> 0.4f
        MarkerState.CURRENT -> 0.65f
        else -> 1f
    }
    val label = if (isJumuah) tr("prayer.jumuah") else tr("prayer.${time.prayer.i18nKey}")
    val shape = RoundedCornerShape(12.dp)

    Box(modifier = modifier.alpha(cellAlpha)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Card)
                .border(
                    width = if (isNext) 1.5.dp else 1.dp,
                    color = if (isNext) Primary.copy(alpha = 0.6f) else Border,
                    shape = shape,
                )
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = time.prayer.icon,
                contentDescription = null,
                tint = if (isNext) Primary else Muted,
            )
            Text(
                label.uppercase(),
                color = if (isJumuah) Primary else Muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp,
                maxLines = 1,
            )
            Text(
                timeLabel,
                color = if (isNext) Primary else Ink,
                fontSize = 19.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace,
            )
        }

        when (state) {
            MarkerState.NEXT -> Badge(
                text = tr("ui.next").uppercase(),
                textColor = Background,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-8).dp)
                    .clip(RoundedCornerShape(50))
                    .background(Primary)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                fontSize = 9.sp,
                weight = FontWeight.Bold,
            )
            MarkerState.CURRENT -> Badge(
                text = tr("ui.passed").uppercase(),
                textColor = Muted,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-7).dp)
                    .clip(RoundedCornerShape(50))
                    .background(Background)
                    .border(1.dp, Border, RoundedCornerShape(50))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                fontSize = 8.sp,
                weight = FontWeight.Medium,
            )
            else -> Unit
        }
    }
}

@Composable
private fun Badge(
    text: String,
    textColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier,
    fontSize: androidx.compose.ui.unit.TextUnit,
    weight: FontWeight,
) {
    Text(
        text,
        color = textColor,
        fontSize = fontSize,
        fontWeight = weight,
        letterSpacing = 1.sp,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}

private fun isJumuah(time: PrayerTime, state: MiqaatUiState): Boolean {
    if (time.prayer != Prayer.DHUHR) return false
    return time.time.atZone(state.zone).dayOfWeek == DayOfWeek.FRIDAY
}

/** Weather/celestial glyph per marker, mirroring the iOS SF Symbols intent. */
private val Prayer.icon: ImageVector
    get() = when (this) {
        Prayer.FAJR -> Icons.Outlined.NightsStay
        Prayer.SUNRISE -> Icons.Filled.WbTwilight
        Prayer.DHUHR -> Icons.Filled.WbSunny
        Prayer.ASR -> Icons.Filled.WbCloudy
        Prayer.MAGHRIB -> Icons.Outlined.Brightness4
        Prayer.ISHA -> Icons.Filled.DarkMode
    }
