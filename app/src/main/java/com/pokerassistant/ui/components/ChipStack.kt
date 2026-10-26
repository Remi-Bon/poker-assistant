package com.pokerassistant.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import com.pokerassistant.ui.theme.blindGradient

private val WhiteChipEdge = Color(0xFFE3E6F2)

/** Number of chips drawn for a blind level: 3 at least, 12 at most. */
fun chipCount(levelIndex: Int): Int = (3 + (levelIndex + 1) * 1.3).toInt().coerceIn(3, 12)

/** Tower of chips (every other one white) in the colors of the blind level, drawn in a 92 x 122 box. */
@Composable
fun ChipStack(levelIndex: Int, modifier: Modifier = Modifier) {
    val stops = blindGradient(levelIndex)
    val n = chipCount(levelIndex)
    Canvas(modifier.aspectRatio(92f / 122f)) {
        val k = size.width / 92f
        val rx = 28f * k
        val ry = 8f * k
        val th = 8f * k
        val irx = rx - 6f * k
        val iry = ry - 2f * k
        val dashes = Stroke(k, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f * k, 3f * k)))
        for (i in 0 until n) {
            val white = i % 2 == 1
            val body = if (white) Color.White else stops.chip
            val edge = if (white) WhiteChipEdge else stops.chipEdge
            val cx = (46f + ((i * 37) % 7 - 3) * 1.1f) * k
            // Base at 106 (the mockup's 114 minus ry) so the bottom edge ellipse ends at 122, inside the box.
            val cy = (106f - i * 8f) * k
            drawOval(edge, Offset(cx - rx, cy + th - ry), Size(rx * 2, ry * 2))
            drawRect(edge, Offset(cx - rx, cy), Size(rx * 2, th))
            drawOval(body, Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2))
            drawOval(
                if (white) stops.chip else Color.White, Offset(cx - irx, cy - iry), Size(irx * 2, iry * 2), alpha = 0.9f,
                style = dashes,
            )
        }
    }
}
