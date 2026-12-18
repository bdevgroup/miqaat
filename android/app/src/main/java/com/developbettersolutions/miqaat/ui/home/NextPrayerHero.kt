package com.developbettersolutions.miqaat.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developbettersolutions.miqaat.i18n.tr
import com.developbettersolutions.miqaat.prayer.SolarPhase
import com.developbettersolutions.miqaat.ui.theme.Border
import com.developbettersolutions.miqaat.ui.theme.Card
import com.developbettersolutions.miqaat.ui.theme.toColor
import com.developbettersolutions.miqaat.vm.MiqaatUiState
import java.time.format.DateTimeFormatter

/** Cream / warm-black legibility pair, shared by every phase (mirrors iOS). */
private val PhaseTextLight = Color.hsl(40f, 0.33f, 0.94f)
private val PhaseTextDark = Color.hsl(40f, 0.14f, 0.10f)

private fun SolarPhase.textColor(): Color = if (textIsLight) PhaseTextLight else PhaseTextDark

/**
 * The hero banner, a port of the iOS `NextPrayerHero`: a time-of-day tinted
 * surface carrying the "next prayer in HH:MM:SS at HH:mm" phrase with the
 * ambient sundial watermark. The radial gradient and text colour crossfade over
 * 0.8s whenever the solar phase changes.
 */
@Composable
fun NextPrayerHero(state: MiqaatUiState, modifier: Modifier = Modifier) {
    val phase = state.solarPhase
    val spec = tween<Color>(durationMillis = 800, easing = EaseInOut)

    val inner by animateColorAsState(phase.inner.toColor(), spec, label = "inner")
    val outer by animateColorAsState(phase.outer.toColor(), spec, label = "outer")
    val sunColor by animateColorAsState(phase.sun.toColor(), spec, label = "sun")
    val text by animateColorAsState(phase.textColor(), spec, label = "text")

    val shape = RoundedCornerShape(16.dp)
    val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .drawBehind {
                drawRect(Card)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(inner, outer),
                        center = Offset(size.width * 0.78f, size.height * 0.3f),
                        radius = 420.dp.toPx(),
                    ),
                )
            }
            .border(1.dp, Border, shape),
    ) {
        // Sundial watermark, top-trailing, faint.
        SunArcView(
            t = phase.t,
            stroke = text,
            sun = sunColor,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 8.dp, end = 4.dp)
                .size(width = 160.dp, height = 96.dp)
                .alpha(0.3f),
        )

        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    tr("ui.next").uppercase(),
                    color = text.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 3.sp,
                )
                state.next?.let { next ->
                    Text(
                        tr("prayer.${next.prayer.i18nKey}"),
                        color = text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .padding(start = 10.dp)
                            .background(text.copy(alpha = 0.15f), RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Text(
                    tr("phase.${phase.id}").uppercase(),
                    color = text.copy(alpha = 0.65f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 3.sp,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 60.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        tr("ui.in").uppercase(),
                        color = text.copy(alpha = 0.65f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 3.sp,
                        modifier = Modifier.padding(end = 8.dp, bottom = 8.dp),
                    )
                    Text(
                        state.countdown,
                        color = text,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
                state.next?.let { next ->
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            tr("ui.at").uppercase(),
                            color = text.copy(alpha = 0.65f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 3.sp,
                            modifier = Modifier.padding(end = 8.dp, bottom = 3.dp),
                        )
                        Text(
                            timeFormat.format(next.time.atZone(state.zone)),
                            color = text.copy(alpha = 0.9f),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        )
                    }
                }
            }
        }
    }
}
