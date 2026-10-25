package com.pokerassistant.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
        drawOval(Color.White.copy(alpha = 0.08f), style = Stroke(1.dp.toPx()))
    }
}
