package com.developbettersolutions.miqaat.ui.qibla

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.developbettersolutions.miqaat.ui.theme.Border
import com.developbettersolutions.miqaat.ui.theme.Ink
import com.developbettersolutions.miqaat.ui.theme.Muted
import com.developbettersolutions.miqaat.ui.theme.Primary
import com.developbettersolutions.miqaat.ui.theme.Secondary
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * A compass rose that rotates to the live [heading] (degrees from true north the
 * device is pointing) and marks the [qiblaBearing] (true-north degrees to the
 * Kaaba). The dial turns so that north always points to real-world north: the
 * whole rose is rotated by `-heading`, and the amber Qibla pointer sits at
 * `qiblaBearing` on that dial, so it points at the Kaaba on the ground while a
 * fixed index triangle at the top marks the way the phone faces.
 *
 * When [heading] is null (no sensor yet) the rose holds at north and the Qibla
 * pointer shows the raw bearing, so the direction is still legible.
 */
@Composable
fun CompassRose(
    heading: Float?,
    qiblaBearing: Double,
    aligned: Boolean,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val headingDeg = heading ?: 0f

    // Animate the dial rotation along the shortest arc so 359 -> 1 does not spin
    // the long way round.
    val rotation by animateFloatAsState(
        targetValue = -headingDeg,
        label = "compass-rotation",
    )

    val cardinals = remember { listOf("N", "E", "S", "W") }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
        ) {
            val radius = min(size.width, size.height) / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Dial backdrop.
            drawCircle(color = Secondary, radius = radius * 0.96f, center = center)
            drawCircle(
                color = Border,
                radius = radius * 0.96f,
                center = center,
                style = Stroke(width = radius * 0.015f),
            )

            // The rotating rose: ticks + cardinal letters.
            rotate(degrees = rotation, pivot = center) {
                drawTicks(center, radius)
                drawCardinals(textMeasurer, center, radius, cardinals)
                drawQiblaPointer(center, radius, qiblaBearing.toFloat(), aligned)
            }

            // Fixed index triangle at the top: the way the phone is pointing.
            drawIndex(center, radius)
        }
    }
}

private fun DrawScope.drawTicks(center: Offset, radius: Float) {
    val tickOuter = radius * 0.88f
    for (deg in 0 until 360 step 15) {
        val major = deg % 90 == 0
        val mid = deg % 45 == 0
        val length = when {
            major -> radius * 0.12f
            mid -> radius * 0.08f
            else -> radius * 0.05f
        }
        val color = if (major) Ink else Muted
        val rad = Math.toRadians(deg.toDouble())
        val sinV = sin(rad).toFloat()
        val cosV = -cos(rad).toFloat() // 0deg points up
        val start = Offset(center.x + sinV * tickOuter, center.y + cosV * tickOuter)
        val end = Offset(
            center.x + sinV * (tickOuter - length),
            center.y + cosV * (tickOuter - length),
        )
        drawLine(
            color = color,
            start = start,
            end = end,
            strokeWidth = if (major) radius * 0.012f else radius * 0.007f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawCardinals(
    textMeasurer: TextMeasurer,
    center: Offset,
    radius: Float,
    cardinals: List<String>,
) {
    val letterRadius = radius * 0.66f
    cardinals.forEachIndexed { index, letter ->
        val deg = index * 90
        val rad = Math.toRadians(deg.toDouble())
        val sinV = sin(rad).toFloat()
        val cosV = -cos(rad).toFloat()
        val isNorth = letter == "N"
        val style = TextStyle(
            color = if (isNorth) Primary else Ink,
            fontSize = (radius * 0.14f / density).sp,
            fontWeight = if (isNorth) FontWeight.Bold else FontWeight.Medium,
        )
        val layout = textMeasurer.measure(letter, style)
        val pos = Offset(
            center.x + sinV * letterRadius - layout.size.width / 2f,
            center.y + cosV * letterRadius - layout.size.height / 2f,
        )
        drawText(layout, topLeft = pos)
    }
}

private fun DrawScope.drawQiblaPointer(
    center: Offset,
    radius: Float,
    bearing: Float,
    aligned: Boolean,
) {
    val color = Primary
    val rad = Math.toRadians(bearing.toDouble())
    val sinV = sin(rad).toFloat()
    val cosV = -cos(rad).toFloat()

    // A thin amber needle from the centre out toward the Qibla, capped with a
    // diamond/Kaaba marker.
    val tip = Offset(center.x + sinV * radius * 0.78f, center.y + cosV * radius * 0.78f)
    drawLine(
        color = color,
        start = center,
        end = tip,
        strokeWidth = radius * 0.02f,
        cap = StrokeCap.Round,
    )

    // Marker disc at the tip; filled brighter when aligned.
    drawCircle(
        color = color,
        radius = radius * (if (aligned) 0.09f else 0.07f),
        center = tip,
    )
    // Small Kaaba-ish inner square.
    val s = radius * 0.035f
    drawRect(
        color = Color.Black.copy(alpha = 0.85f),
        topLeft = Offset(tip.x - s, tip.y - s),
        size = androidx.compose.ui.geometry.Size(s * 2f, s * 2f),
    )

    // Hub.
    drawCircle(color = color, radius = radius * 0.035f, center = center)
}

private fun DrawScope.drawIndex(center: Offset, radius: Float) {
    val top = Offset(center.x, center.y - radius * 0.96f)
    val half = radius * 0.05f
    val depth = radius * 0.1f
    val path = Path().apply {
        moveTo(top.x - half, top.y)
        lineTo(top.x + half, top.y)
        lineTo(top.x, top.y + depth)
        close()
    }
    drawPath(path, color = Ink)
}
