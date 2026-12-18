package com.developbettersolutions.miqaat.ui.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * The ambient sundial watermark, a Compose port of the iOS `SunArcView.swift`:
 * a shallow quadratic arc with the sun riding along it at the current solar
 * phase position [t], a dashed baseline, eight pulsing rays and a soft halo.
 * Drawn in the same 100x60 coordinate space as the desktop/iOS SVG, scaled to
 * fit. Purely decorative, so it ignores touches.
 *
 * @param t sun position along the arc, 0 (Fajr) .. 1 (Isha).
 * @param stroke arc + baseline colour (the phase's text colour).
 * @param sun sun dot + ray colour (the phase's sun colour).
 */
@Composable
fun SunArcView(
    t: Double,
    stroke: Color,
    sun: Color,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "sunPulse")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    Canvas(modifier = modifier) {
        val s = min(size.width / 100f, size.height / 60f)

        // Sun position along the quadratic bezier (control at 50,-5).
        val u = t.coerceIn(0.0, 1.0)
        val mu = 1 - u
        val px = (mu * mu * 10 + 2 * mu * u * 50 + u * u * 90).toFloat() * s
        val py = (mu * mu * 50 + 2 * mu * u * -5 + u * u * 50).toFloat() * s
        val p = Offset(px, py)

        // Arc.
        val arc = Path().apply {
            moveTo(10 * s, 50 * s)
            quadraticTo(50 * s, -5 * s, 90 * s, 50 * s)
        }
        drawPath(arc, color = stroke.copy(alpha = 0.55f), style = Stroke(width = 0.8f * s))

        // Dashed baseline.
        drawLine(
            color = stroke.copy(alpha = 0.4f),
            start = Offset(6 * s, 50 * s),
            end = Offset(94 * s, 50 * s),
            strokeWidth = 0.4f * s,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.2f * s, 2.5f * s)),
        )

        // Eight rays at 45 degrees, pulsing gently.
        val rayAlpha = 0.85f - 0.45f * pulse
        for (i in 0 until 8) {
            val rad = (i * 45.0 - 90.0) * PI / 180.0
            val c = cos(rad).toFloat()
            val sn = sin(rad).toFloat()
            drawLine(
                color = sun.copy(alpha = rayAlpha),
                start = Offset(p.x + c * 5.2f * s, p.y + sn * 5.2f * s),
                end = Offset(p.x + c * 8.2f * s, p.y + sn * 8.2f * s),
                strokeWidth = 0.55f * s,
                cap = StrokeCap.Round,
            )
        }

        // Static halo ring.
        drawCircle(
            color = sun.copy(alpha = 0.5f),
            radius = 7 * s,
            center = p,
            style = Stroke(width = 0.6f * s),
        )

        // Sun core, pulsing in scale (1 .. 1.12).
        drawCircle(
            color = sun,
            radius = 3.5f * s * (1f + 0.12f * pulse),
            center = p,
        )
    }
}
