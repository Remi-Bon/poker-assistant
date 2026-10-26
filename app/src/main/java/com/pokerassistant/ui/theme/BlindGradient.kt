package com.pokerassistant.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** Three background colors plus the chip body/edge colors for one blind level. */
data class GradientStops(val top: Color, val mid: Color, val bottom: Color, val chip: Color, val chipEdge: Color)

// Anchors at level indices 0, 2, 4, 6: mint, sky, lavender, peach.
private val Anchors = listOf(
    GradientStops(Color(0xFFD3F5E8), Color(0xFFA6DCDC), Color(0xFF92BFD8), Color(0xFF6CC4B4), Color(0xFF4A9C94)),
    GradientStops(Color(0xFFD6E8FF), Color(0xFFAEC9F6), Color(0xFF97ACE8), Color(0xFF7AA2EE), Color(0xFF5679C4)),
    GradientStops(Color(0xFFEADCFC), Color(0xFFCAB3F2), Color(0xFFA99BE0), Color(0xFFA98AF0), Color(0xFF7B62C4)),
    GradientStops(Color(0xFFFFE3CF), Color(0xFFFBBCB0), Color(0xFFE497B4), Color(0xFFF28B78), Color(0xFFC4604F)),
)

/** Colors for [levelIndex], blended between the two surrounding anchors; clamped outside 0..6. */
fun blindGradient(levelIndex: Int): GradientStops {
    val pos = levelIndex.coerceIn(0, 6) / 2f
    val lo = pos.toInt().coerceAtMost(Anchors.size - 2)
    val f = pos - lo
    val a = Anchors[lo]
    val b = Anchors[lo + 1]
    return GradientStops(
        lerp(a.top, b.top, f), lerp(a.mid, b.mid, f), lerp(a.bottom, b.bottom, f),
        lerp(a.chip, b.chip, f), lerp(a.chipEdge, b.chipEdge, f),
    )
}

@Composable
fun GradientBackground(levelIndex: Int, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val stops = blindGradient(levelIndex)
    val spec = tween<Color>(1500)
    val top by animateColorAsState(stops.top, spec, label = "gradTop")
    val mid by animateColorAsState(stops.mid, spec, label = "gradMid")
    val bottom by animateColorAsState(stops.bottom, spec, label = "gradBottom")
    Box(
        modifier.fillMaxSize().drawBehind {
            drawRect(Brush.linearGradient(listOf(top, mid, bottom), Offset.Zero, Offset(size.width * 0.27f, size.height)))
        },
        content = content,
    )
}
