package com.pokerassistant.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pokerassistant.domain.Player
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.InkSoft

private val PlayerColors = listOf(
    0xFFFFB3C1, 0xFFFFE08A, 0xFFA8EBC9, 0xFFB5C9FF, 0xFFE2BDFF,
    0xFF9FE8EE, 0xFFFFC8A2, 0xFFA7D8FF, 0xFFD5EC9C, 0xFFE8D3B0,
).map { Color(it) }

/** Ten pastel colors indexed by (id - 1) % 10, so ids 1..10 are distinct and 11 wraps to 1. */
fun playerColor(playerId: Long): Color = PlayerColors[Math.floorMod(playerId - 1, 10L).toInt()]

/** Absent / eliminated look: the disc fades toward white but stays opaque (alpha would let the drop shadow show through). */
internal fun dimmedColor(color: Color): Color = lerp(color, Color.White, 0.55f)

/** Colored disc with the player's initial. No semantics of its own: the caller describes it. */
@Composable
fun PlayerAvatar(player: Player, size: Dp = 40.dp, modifier: Modifier = Modifier, dimmed: Boolean = false) {
    val fontSize = with(LocalDensity.current) { (size * 0.4f).toSp() }
    Box(
        modifier
            .size(size)
            .shadow(3.dp, CircleShape, clip = false, ambientColor = Ink.copy(alpha = 0.22f))
            .background(if (dimmed) dimmedColor(playerColor(player.id)) else playerColor(player.id), CircleShape)
            .border(2.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            player.name.trim().take(1).uppercase().ifEmpty { "?" },
            color = if (dimmed) InkSoft else Ink,
            fontSize = fontSize,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Dims an avatar or a name. ModulateAlpha: no offscreen layer, which would clip the avatar's shadow to its bounds. */
fun Modifier.dim(alpha: Float = 0.6f): Modifier =
    graphicsLayer { this.alpha = alpha; compositingStrategy = CompositingStrategy.ModulateAlpha }
