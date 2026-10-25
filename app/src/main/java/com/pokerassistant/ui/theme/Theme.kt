package com.pokerassistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Background = Color(0xFF0A0B0F)
val Surface = Color(0xFF17181E)
val Avatar = Color(0xFF1D2029)
val AvatarBorder = Color(0xFF2B2E38)
val AvatarBorderRole = Color(0xFF3A3E4B)
val TextPrimary = Color(0xFFF5F5F7)
val TextMuted = Color(0xFF8E8E93)
val DealerColor = Color(0xFFF5F5F7)
val SmallBlindColor = Color(0xFF5AC8FA)
val BigBlindColor = Color(0xFFFF9F0A)
val FeltLight = Color(0xFF1F8F6C)
val FeltMid = Color(0xFF0F4A43)
val FeltDark = Color(0xFF0A2F33)

private val Colors = darkColorScheme(
    background = Background,
    surface = Surface,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    primary = TextPrimary,
    onPrimary = Background,
)

@Composable
fun PokerTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, content = content)
}
