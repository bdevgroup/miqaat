package com.developbettersolutions.miqaat.ui.theme

import androidx.compose.ui.graphics.Color
import com.developbettersolutions.miqaat.prayer.Hsl

// Sunrise brand palette: gold on warm near-black. Values mirror the iOS
// `Theme.swift` tokens (HSL), so Android, iOS and desktop share one palette.
private fun hsl(h: Float, s: Float, l: Float): Color = Color.hsl(h, s, l)

val Background = hsl(40f, 0.14f, 0.05f) // screen bg (warm near-black)
val Card = hsl(40f, 0.14f, 0.08f)       // card surface
val Secondary = hsl(40f, 0.14f, 0.14f)  // chips / skeleton fill
val Border = hsl(40f, 0.14f, 0.16f)     // 1px strokes, dividers
val Ink = hsl(40f, 0.33f, 0.94f)        // primary text (cream)
val Muted = hsl(36f, 0.10f, 0.63f)      // secondary text
val Faint = hsl(36f, 0.10f, 0.50f)      // faint text
val Primary = hsl(33f, 0.51f, 0.62f)    // amber accent
val Accent = hsl(33f, 0.51f, 0.22f)     // badge bg
val AccentInk = hsl(33f, 0.51f, 0.78f)  // badge text
val GoldSoft = hsl(33f, 0.51f, 0.70f)

// Back-compat aliases used across the app (iOS: gold=primary, panel=card, line=border).
val Gold = Primary
val Panel = Card
val Line = Border

/** Convert a core [Hsl] (from [com.developbettersolutions.miqaat.prayer.SolarPhase]) to a Compose [Color]. */
fun Hsl.toColor(): Color = Color.hsl(h.toFloat(), s.toFloat(), l.toFloat())
