package com.pokerassistant.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import android.os.Build
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pokerassistant.ui.theme.GlassBorder
import com.pokerassistant.ui.theme.GlassFill
import com.pokerassistant.ui.theme.Ink

internal val GlassShape = RoundedCornerShape(20.dp)

/** Translucent white card (no blur) used for every surface of the pastel look; [fill] and [borderColor] mark a selected card. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier, fill: Color = GlassFill, borderColor: Color = GlassBorder,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            // The fill is translucent, so the shadow shows through it: both shadow colors must stay faint.
            // Before API 28 the shadow colors are ignored and a black shadow would show through the fill.
            .then(
                if (Build.VERSION.SDK_INT >= 28) {
                    Modifier.shadow(6.dp, GlassShape, clip = false, ambientColor = Ink.copy(alpha = 0.08f), spotColor = Ink.copy(alpha = 0.08f))
                } else {
                    Modifier
                },
            )
            .background(fill, GlassShape)
            .border(1.dp, borderColor, GlassShape),
        content = content,
    )
}
