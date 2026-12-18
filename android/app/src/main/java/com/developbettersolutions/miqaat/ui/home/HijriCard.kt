package com.developbettersolutions.miqaat.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developbettersolutions.miqaat.i18n.LocalAppLang
import com.developbettersolutions.miqaat.i18n.tr
import com.developbettersolutions.miqaat.ui.components.MiqCard
import com.developbettersolutions.miqaat.ui.theme.Ink
import com.developbettersolutions.miqaat.ui.theme.Muted
import com.developbettersolutions.miqaat.vm.MiqaatUiState
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Wall clock + Gregorian date + Hijri date in one compact row, a port of the
 * iOS `HijriCardView`. The Hijri date comes from the offline Umm al-Qura
 * calendar via [MiqaatUiState.hijri]; the clock and Gregorian date tick from
 * [MiqaatUiState.now] in the location's zone.
 */
@Composable
fun HijriCard(state: MiqaatUiState, modifier: Modifier = Modifier) {
    val lang = LocalAppLang.current
    val hijri = state.hijri
    val now = state.now.atZone(state.zone)

    val hhmm = DateTimeFormatter.ofPattern("HH:mm")
    val ss = DateTimeFormatter.ofPattern("ss")
    val dateFormat = DateTimeFormatter
        .ofLocalizedDate(FormatStyle.FULL)
        .withLocale(lang.locale)

    MiqCard(modifier = modifier, padding = 14) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        hhmm.format(now),
                        color = Ink,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.Monospace,
                    )
                    Text(
                        ":" + ss.format(now),
                        color = Muted,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.Monospace,
                    )
                }
                Text(
                    dateFormat.format(now),
                    color = Muted,
                    fontSize = 12.sp,
                    maxLines = 1,
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "${hijri.day} ${if (lang.isRtl) hijri.monthAr else hijri.monthEn}",
                    color = Ink,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                )
                Text(
                    "${hijri.year} ${tr("hijri.ah")}",
                    color = Muted,
                    fontSize = 12.sp,
                )
            }
        }
    }
}
