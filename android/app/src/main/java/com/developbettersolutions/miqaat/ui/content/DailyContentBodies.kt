package com.developbettersolutions.miqaat.ui.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import com.developbettersolutions.miqaat.content.AttributedAyah
import com.developbettersolutions.miqaat.content.Hadith
import com.developbettersolutions.miqaat.i18n.AppLang
import com.developbettersolutions.miqaat.i18n.LocalAppLang
import com.developbettersolutions.miqaat.i18n.tr
import com.developbettersolutions.miqaat.ui.theme.Ink
import com.developbettersolutions.miqaat.ui.theme.Muted
import com.developbettersolutions.miqaat.ui.theme.Primary

/** Arabic scripture, laid out right-to-left and trailing-aligned. */
@Composable
private fun ArabicText(text: String, fontSize: Int) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
            text = text,
            color = Ink,
            fontSize = fontSize.sp,
            lineHeight = (fontSize + 12).sp,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * An ayah (Arabic + translation + reference + the mandatory source line),
 * shared by the verse and surah tabs. Mirrors the iOS `ayahBody`.
 */
@Composable
internal fun AyahBody(verse: AttributedAyah, reference: String) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ArabicText(verse.ayah.arabic, 20)
        if (verse.ayah.translation.isNotEmpty()) {
            Text(verse.ayah.translation, color = Ink.copy(alpha = 0.92f))
        }
        Text(reference, color = Primary, fontWeight = FontWeight.Medium, fontSize = 13.sp)
        SourceLine(
            platform = verse.attribution.platform,
            suffix = verse.attribution.creditSuffix,
            url = verse.attribution.sourceUrl,
        )
    }
}

/** A hadith (title + Arabic + translation + grade + source). Mirrors iOS. */
@Composable
internal fun HadithBody(hadith: Hadith) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (hadith.title.isNotEmpty()) {
            Text(hadith.title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
        if (hadith.arabic.isNotEmpty()) {
            ArabicText(hadith.arabic, 19)
        }
        if (hadith.translation.isNotEmpty() && LocalAppLang.current != AppLang.AR) {
            Text(hadith.translation, color = Ink.copy(alpha = 0.92f))
        }
        if (hadith.grade.isNotEmpty()) {
            Text("${tr("hadith.grade")}: ${hadith.grade}", color = Muted, fontSize = 12.sp)
        }
        SourceLine(platform = hadith.attribution.platform, suffix = "", url = hadith.attribution.sourceUrl)
    }
}
