package com.pokerassistant.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import com.pokerassistant.ui.theme.FeltDark
import com.pokerassistant.ui.theme.FeltLight
import com.pokerassistant.ui.theme.FeltMid
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TableFelt(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        // CSS box-shadow 0 18px 40px rgba(15,74,67,.35): a soft glow below the table, drawn as a radial
        // gradient squashed to the oval's proportions.
        val glow = 40.dp.toPx()
        val r = size.width / 2 + glow
        scale(1f, size.height / size.width, pivot = Offset(size.width / 2, size.height / 2 + 18.dp.toPx())) {
            drawCircle(
                Brush.radialGradient(
                    (size.width / 2 - glow) / r to FeltMid.copy(alpha = 0.35f), 1f to Color.Transparent,
                    center = center.copy(y = center.y + 18.dp.toPx()), radius = r,
                ),
                radius = r, center = center.copy(y = center.y + 18.dp.toPx()),
            )
        }
        // CSS linear-gradient(160deg): the gradient line runs through the centre at 160 degrees.
        val a = Math.toRadians(160.0)
        val dx = sin(a).toFloat()
        val dy = -cos(a).toFloat()
        val half = (abs(size.width * dx) + abs(size.height * dy)) / 2
        val c = Offset(size.width / 2, size.height / 2)
        val brush = Brush.linearGradient(
            0f to FeltLight, 0.55f to FeltMid, 1f to FeltDark,
            start = Offset(c.x - dx * half, c.y - dy * half),
            end = Offset(c.x + dx * half, c.y + dy * half),
        )
        drawOval(brush)
        // CSS inset 0 -20px 40px rgba(0,0,0,.25): the bottom edge sinks slightly.
        drawOval(Brush.verticalGradient(0.6f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.25f)))
        // Rim inset by half its width so the whole stroke stays inside the canvas.
        val stroke = 1.dp.toPx()
        drawOval(
            Color.White.copy(alpha = 0.08f), topLeft = Offset(stroke / 2, stroke / 2),
            size = Size(size.width - stroke, size.height - stroke), style = Stroke(stroke),
        )
    }
}
