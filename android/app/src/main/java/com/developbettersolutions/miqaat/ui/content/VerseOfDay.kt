package com.developbettersolutions.miqaat.ui.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developbettersolutions.miqaat.i18n.tr
import com.developbettersolutions.miqaat.ui.theme.Muted

/**
 * Verse-of-the-day body: a rotating ayah from Surah Al-Kahf (the Friday surah),
 * fetched from QuranEnc and shown with its mandatory, non-dismissable
 * attribution line, reproducing the iOS `VerseOfDayView`. Cache-first, so it
 * renders offline after the first fetch.
 *
 * This renders no card chrome of its own so the Home tab can host it inside a
 * `MiqCard`; the standalone card is provided by the caller.
 */
@Composable
fun VerseOfDay(modifier: Modifier = Modifier) {
    val (state, retry) = rememberVerseOfDay()
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint = Muted,
                modifier = Modifier.padding(end = 6.dp),
            )
            Text(
                tr("verse.title").uppercase(),
                color = Muted,
                fontSize = 11.sp,
                letterSpacing = 2.sp,
            )
        }
        when (state) {
            is Load.Loading -> DailyContentSkeleton()
            is Load.Failed -> FailedRow(onRetry = retry)
            is Load.Ok -> AyahBody(state.value, reference = "Al-Kahf · 18:${state.value.ayah.aya}")
        }
    }
}
