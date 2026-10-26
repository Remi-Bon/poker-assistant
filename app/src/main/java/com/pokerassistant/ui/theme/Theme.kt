package com.pokerassistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Pastel look: dark ink text on translucent white glass over the level gradient.
val Ink = Color(0xFF1F2F4D)
val InkSoft = Color(0xFF263556)
val OnInk = Color(0xFFFFFFFF)
val GlassFill = Color.White.copy(alpha = 0.42f)
val GlassFillStrong = Color.White.copy(alpha = 0.70f)
val GlassBorder = Color.White.copy(alpha = 0.70f)
val DealerDot = Color(0xFFFFFFFF)
val SmallBlindDot = Color(0xFF8EC5FF)
val BigBlindDot = Color(0xFFFFC58F)
// Dark enough for >= 4.5:1 on every gradient colour (worst case: the lavender bottom).
val ErrorInk = Color(0xFF6E120E)

private val Colors = lightColorScheme(
    primary = Ink,
    onPrimary = OnInk,
    background = Color.Transparent,
    onBackground = Ink,
    surface = Color(0xFFF7F9FD),
    onSurface = Ink,
)

// Material's bodyLarge forces a 24sp line height and 0.5sp tracking on every Text; the mockup uses the
// font's natural line height, no extra tracking, and tabular figures so numbers do not jiggle.
private val Type = Typography(
    bodyLarge = TextStyle(fontSize = 16.sp, fontFeatureSettings = "tnum"),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun PokerTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, typography = Type, content = content)
}
