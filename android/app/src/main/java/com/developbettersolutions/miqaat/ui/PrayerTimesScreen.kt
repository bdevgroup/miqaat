package com.developbettersolutions.miqaat.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.developbettersolutions.miqaat.model.PrayerTime
import com.developbettersolutions.miqaat.service.Location
import com.developbettersolutions.miqaat.service.LocationProvider
import com.developbettersolutions.miqaat.service.PrayerTimeService
import com.developbettersolutions.miqaat.service.StubLocationProvider
import com.developbettersolutions.miqaat.service.StubPrayerTimeService
import com.developbettersolutions.miqaat.ui.theme.Gold
import com.developbettersolutions.miqaat.ui.theme.GoldSoft
import com.developbettersolutions.miqaat.ui.theme.Ink
import com.developbettersolutions.miqaat.ui.theme.Line
import com.developbettersolutions.miqaat.ui.theme.MiqaatTheme
import com.developbettersolutions.miqaat.ui.theme.Muted
import com.developbettersolutions.miqaat.ui.theme.Panel
import java.time.Duration
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/**
 * Today's prayer schedule with a live next-prayer highlight and countdown.
 * Uses the stub services for now (see `service/`).
 */
@Composable
fun PrayerTimesScreen(
    locationProvider: LocationProvider = StubLocationProvider(),
    service: PrayerTimeService = StubPrayerTimeService(),
) {
    val location = remember { locationProvider.current() }
    val schedule = remember(location) { service.schedule(location) }

    // Tick once a second to drive the countdown.
    var now by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalTime.now()
            kotlinx.coroutines.delay(1000)
        }
    }

    val next = schedule.next(now)

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column {
            Text(location.name, color = Ink, fontWeight = FontWeight.SemiBold)
            if (next != null) {
                val d = Duration.between(now, next.time)
                Text(
                    "${next.prayer.displayName} in ${formatCountdown(d)}",
                    color = GoldSoft,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Panel),
        ) {
            schedule.times.forEachIndexed { index, time ->
                PrayerRow(time, isNext = time == next)
                if (index != schedule.times.lastIndex) {
                    HorizontalDivider(color = Line)
                }
            }
        }
    }
}

@Composable
private fun PrayerRow(time: PrayerTime, isNext: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isNext) Modifier.background(Gold.copy(alpha = 0.08f)) else Modifier)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            time.prayer.displayName,
            color = if (isNext) Gold else Ink,
            fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f),
        )
        Text(
            time.time.format(TIME_FORMAT),
            color = if (isNext) Gold else Muted,
            textAlign = TextAlign.End,
        )
    }
}

private fun formatCountdown(d: Duration): String {
    val total = d.seconds.coerceAtLeast(0)
    return "%02d:%02d:%02d".format(total / 3600, (total % 3600) / 60, total % 60)
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0C0A)
@Composable
private fun PrayerTimesPreview() {
    MiqaatTheme { PrayerTimesScreen() }
}
