package com.developbettersolutions.miqaat.ui.content

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developbettersolutions.miqaat.i18n.tr
import com.developbettersolutions.miqaat.ui.theme.Border
import com.developbettersolutions.miqaat.ui.theme.Card
import com.developbettersolutions.miqaat.ui.theme.Ink
import com.developbettersolutions.miqaat.ui.theme.Muted
import com.developbettersolutions.miqaat.ui.theme.Primary
import com.developbettersolutions.miqaat.vm.MiqaatUiState
import kotlin.math.roundToInt

private enum class DailyTab(val titleKey: String, val icon: ImageVector) {
    QIBLA("qibla.title", Icons.Filled.Explore),
    VERSE("verse.title", Icons.AutoMirrored.Filled.MenuBook),
    SURAH("surahday.title", Icons.Filled.AutoStories),
    HADITH("hadith.ofday.title", Icons.AutoMirrored.Filled.Article),
}

/**
 * The home "daily" card: a single card with pill tabs that swap between the
 * Qibla readout, the verse of the day, the surah of the day and the hadith of
 * the day, mirroring the iOS `DailyTabsView`. Each content tab loads cache-first
 * on first open (skeleton shimmer while loading) and carries its enforced
 * attribution line.
 */
@Composable
fun DailyTabs(state: MiqaatUiState, modifier: Modifier = Modifier) {
    var tab by remember { mutableStateOf(DailyTab.QIBLA) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Card,
        border = BorderStroke(1.dp, Border),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TabBar(tab) { tab = it }
            HorizontalDivider(color = Border)
            when (tab) {
                DailyTab.QIBLA -> QiblaContent(state)
                DailyTab.VERSE -> VerseContent()
                DailyTab.SURAH -> SurahContent()
                DailyTab.HADITH -> HadithContent()
            }
        }
    }
}

@Composable
private fun TabBar(active: DailyTab, onSelect: (DailyTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (t in DailyTab.entries) {
            val selected = t == active
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (selected) Primary.copy(alpha = 0.18f) else Color.Transparent)
                    .border(
                        1.dp,
                        if (selected) Primary.copy(alpha = 0.5f) else Border,
                        CircleShape,
                    )
                    .clickable { onSelect(t) }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Icon(
                    t.icon,
                    contentDescription = null,
                    tint = if (selected) Ink else Muted,
                    modifier = Modifier.padding(end = 1.dp),
                )
                Text(
                    tr(t.titleKey),
                    color = if (selected) Ink else Muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

// MARK: Tab contents

@Composable
private fun QiblaContent(state: MiqaatUiState) {
    val qibla = state.qibla
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (state.heading != null) {
            Text(
                tr("qibla.live").uppercase(),
                color = Primary,
                fontSize = 9.sp,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
            )
        }
        Text(
            "%.1f°".format(qibla.bearing),
            color = Ink,
            fontSize = 30.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 10.dp),
        )
        Text(
            "${qibla.distanceKm.roundToInt()} km ${tr("qibla.to_makkah")}",
            color = Muted,
            fontSize = 13.sp,
        )
    }
}

@Composable
private fun VerseContent() {
    val (state, retry) = rememberVerseOfDay()
    when (state) {
        is Load.Loading -> DailyContentSkeleton()
        is Load.Failed -> FailedRow(onRetry = retry)
        is Load.Ok -> AyahBody(state.value, reference = "${tr("verse.surah")} · 18:${state.value.ayah.aya}")
    }
}

@Composable
private fun SurahContent() {
    val (state, retry) = rememberSurahOfDay()
    when (state) {
        is Load.Loading -> DailyContentSkeleton()
        is Load.Failed -> FailedRow(onRetry = retry)
        is Load.Ok -> {
            val (verse, sura) = state.value
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${tr("surahday.surah")} $sura",
                    color = Primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                AyahBody(verse, reference = "$sura:1")
            }
        }
    }
}

@Composable
private fun HadithContent() {
    val (state, retry) = rememberHadithOfDay()
    when (state) {
        is Load.Loading -> DailyContentSkeleton()
        is Load.Failed -> FailedRow(onRetry = retry)
        is Load.Ok -> HadithBody(state.value)
    }
}
