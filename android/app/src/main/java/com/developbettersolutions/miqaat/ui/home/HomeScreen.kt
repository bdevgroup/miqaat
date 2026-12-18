package com.developbettersolutions.miqaat.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developbettersolutions.miqaat.i18n.LocalAppLang
import com.developbettersolutions.miqaat.i18n.tr
import com.developbettersolutions.miqaat.model.Prayer
import com.developbettersolutions.miqaat.ui.components.MiqCard
import com.developbettersolutions.miqaat.ui.theme.Border
import com.developbettersolutions.miqaat.ui.theme.Card
import com.developbettersolutions.miqaat.ui.theme.Ink
import com.developbettersolutions.miqaat.ui.theme.Muted
import com.developbettersolutions.miqaat.ui.theme.Primary
import com.developbettersolutions.miqaat.vm.LocationState
import com.developbettersolutions.miqaat.vm.MiqaatUiState
import java.time.format.DateTimeFormatter

/**
 * Foundation Home tab: header + next-prayer countdown + the localised prayer
 * list. The rich hero (solar-phase gradient, sun arc), the 3-column grid, the
 * Hijri card and the daily content tabs are built by the Home/Content feature
 * sessions; this keeps the app runnable and correct in the meantime.
 */
@Composable
fun HomeScreen(
    state: MiqaatUiState,
    notificationsEnabled: Boolean,
    onToggleNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val timeFormat = DateTimeFormatter.ofPattern("HH:mm")
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (state.locationState == LocationState.DENIED) {
                    Icons.Filled.LocationOff
                } else {
                    Icons.Filled.LocationOn
                },
                contentDescription = null,
                tint = Primary,
                modifier = Modifier.padding(end = 8.dp),
            )
            Text(
                state.location.name,
                color = Ink,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onToggleNotifications) {
                Icon(
                    if (notificationsEnabled) Icons.Filled.Notifications else Icons.Filled.NotificationsOff,
                    contentDescription = null,
                    tint = if (notificationsEnabled) Primary else Muted,
                )
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Filled.Settings, contentDescription = tr("settings.title"), tint = Muted)
            }
        }

        // Next prayer summary
        val next = state.next
        if (next != null) {
            val name = tr("prayer.${next.prayer.i18nKey}")
            Text(
                "${tr("ui.next")}: $name ${tr("ui.in")} ${state.countdown}",
                color = Primary,
                fontWeight = FontWeight.Medium,
            )
        }

        // Prayer list
        val schedule = state.schedule
        if (schedule == null) {
            Text(tr("content.error"), color = Muted)
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Card),
            ) {
                schedule.times.forEachIndexed { index, time ->
                    val isNext = time == next
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (isNext) Modifier.background(Primary.copy(alpha = 0.08f)) else Modifier)
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            tr("prayer.${time.prayer.i18nKey}"),
                            color = if (isNext) Primary else Ink,
                            fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            timeFormat.format(time.time.atZone(state.zone)),
                            color = if (isNext) Primary else Muted,
                            textAlign = TextAlign.End,
                        )
                    }
                    if (index != schedule.times.lastIndex) HorizontalDivider(color = Border)
                }
            }
        }

        // Verse of the day (placeholder until the Content session wires the client)
        MiqCard {
            val lang = LocalAppLang.current
            Text(tr("verse.title").uppercase(), color = Muted, fontWeight = FontWeight.SemiBold)
            Text(
                tr("content.loading"),
                color = Ink,
                modifier = Modifier.padding(top = 10.dp),
            )
            Text(tr("verse.surah"), color = Muted, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

/** i18n key suffix for a prayer marker (prayer.<key>). */
val Prayer.i18nKey: String
    get() = when (this) {
        Prayer.FAJR -> "fajr"
        Prayer.SUNRISE -> "sunrise"
        Prayer.DHUHR -> "dhuhr"
        Prayer.ASR -> "asr"
        Prayer.MAGHRIB -> "maghrib"
        Prayer.ISHA -> "isha"
    }
