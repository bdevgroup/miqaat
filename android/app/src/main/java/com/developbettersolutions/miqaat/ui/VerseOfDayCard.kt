package com.developbettersolutions.miqaat.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.developbettersolutions.miqaat.R
import com.developbettersolutions.miqaat.ui.theme.Faint
import com.developbettersolutions.miqaat.ui.theme.Ink
import com.developbettersolutions.miqaat.ui.theme.MiqaatTheme
import com.developbettersolutions.miqaat.ui.theme.Muted
import com.developbettersolutions.miqaat.ui.theme.Panel

/**
 * Verse-of-the-day card.
 *
 * TODO: fetch an Al-Kahf ayah from the content APIs (QuranEnc) with the enforced
 * attribution line, as the desktop and the Expo scaffold do. The
 * `@miqaat/content` TypeScript package cannot run here; this app calls the same
 * endpoints and reproduces the attribution contract. Placeholder text for now.
 */
@Composable
fun VerseOfDayCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Panel)
            .padding(18.dp),
    ) {
        Text(
            stringResource(R.string.verse_of_the_day).uppercase(),
            color = Faint,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            "The verse of the day will appear here once the content client is wired up.",
            color = Ink,
            modifier = Modifier.padding(top = 10.dp),
        )
        Text(
            "Surah Al-Kahf",
            color = Muted,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0C0A)
@Composable
private fun VerseOfDayPreview() {
    MiqaatTheme { VerseOfDayCard() }
}
