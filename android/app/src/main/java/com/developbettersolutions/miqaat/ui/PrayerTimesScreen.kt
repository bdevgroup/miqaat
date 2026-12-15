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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.developbettersolutions.miqaat.model.Prayer
import com.developbettersolutions.miqaat.model.PrayerSchedule
import com.developbettersolutions.miqaat.model.PrayerTime
import com.developbettersolutions.miqaat.ui.theme.Gold
import com.developbettersolutions.miqaat.ui.theme.GoldSoft
import com.developbettersolutions.miqaat.ui.theme.Ink
import com.developbettersolutions.miqaat.ui.theme.Line
import com.developbettersolutions.miqaat.ui.theme.MiqaatTheme
import com.developbettersolutions.miqaat.ui.theme.Muted
import com.developbettersolutions.miqaat.ui.theme.Panel
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/**
 * Today's prayer schedule with a live next-prayer highlight and countdown.
 * Presentational: the schedule and the current instant are supplied by the
 * caller (see MainActivity), which owns location and the per-second tick.
 */
@Composable
fun PrayerTimesScreen(
    locationName: String,
    schedule: PrayerSchedule?,
    now: Instant,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column {
            Text(locationName, color = Ink, fontWeight = FontWeight.SemiBold)
            val next = schedule?.next(now)
            if (next != null) {
                val d = Duration.between(now, next.time)
                Text(
                    "${next.prayer.displayName} in ${formatCountdown(d)}",
                    color = GoldSoft,
                )
            }
        }

        if (schedule == null) {
            Text(
                "Prayer times are not available for this location today.",
                color = Muted,
            )
            return@Column
        }

        val zone = ZoneId.of(schedule.zoneId)
        val next = schedule.next(now)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Panel),
        ) {
            schedule.times.forEachIndexed { index, time ->
                PrayerRow(time, zone, isNext = time == next)
                if (index != schedule.times.lastIndex) {
                    HorizontalDivider(color = Line)
                }
            }
        }
    }
}

@Composable
private fun PrayerRow(time: PrayerTime, zone: ZoneId, isNext: Boolean) {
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
            TIME_FORMAT.format(time.time.atZone(zone)),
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
    val base = Instant.parse("2026-03-20T05:00:00Z")
    val sample = PrayerSchedule(
        times = listOf(
            PrayerTime(Prayer.FAJR, base),
            PrayerTime(Prayer.SUNRISE, base.plusSeconds(4500)),
            PrayerTime(Prayer.DHUHR, base.plusSeconds(26000)),
            PrayerTime(Prayer.ASR, base.plusSeconds(38000)),
            PrayerTime(Prayer.MAGHRIB, base.plusSeconds(47000)),
            PrayerTime(Prayer.ISHA, base.plusSeconds(51000)),
        ),
        zoneId = "Asia/Riyadh",
    )
    MiqaatTheme {
        PrayerTimesScreen("Makkah", sample, base.plusSeconds(1000))
    }
}
