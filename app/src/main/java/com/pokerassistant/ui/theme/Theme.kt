package com.pokerassistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Background = Color(0xFF0A0B0F)
val SurfaceColor = Color(0xFF17181E)
val SurfaceBorder = Color(0xFF23252D)
val Avatar = Color(0xFF1D2029)
val AvatarBorder = Color(0xFF2B2E38)
val AvatarBorderRole = Color(0xFF3A3E4B)
val TextPrimary = Color(0xFFF5F5F7)
val TextSecondary = Color(0xFFC7C7CC)
val TextMuted = Color(0xFF8E8E93)
val TextFaint = Color(0xFF5B5F6B)
val DealerColor = Color(0xFFF5F5F7)
val SmallBlindColor = Color(0xFF5AC8FA)
val BigBlindColor = Color(0xFFFF9F0A)
val ErrorColor = Color(0xFFFF453A)
val FeltLight = Color(0xFF1F8F6C)
val FeltMid = Color(0xFF0F4A43)
val FeltDark = Color(0xFF0A2F33)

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
val ErrorInk = Color(0xFFB3261E)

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
