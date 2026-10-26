package com.pokerassistant.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokerassistant.ui.theme.GlassBorder
import com.pokerassistant.ui.theme.GlassFill
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.InkSoft
import com.pokerassistant.ui.theme.OnInk

/** Main action: ink pill, white text. Disabled it turns into glass with `InkSoft` text (readable, not faded). */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick, modifier.heightIn(min = 54.dp), enabled = enabled, shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Ink, contentColor = OnInk, disabledContainerColor = GlassFill, disabledContentColor = InkSoft,
        ),
    ) { Text(text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
}

/** Secondary action: translucent white pill with a hairline, `Ink` text; disabled it fades as a whole. */
@Composable
fun GlassButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick, modifier.heightIn(min = 48.dp), enabled = enabled, shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = GlassFill, contentColor = Ink,
            disabledContainerColor = GlassFill.copy(alpha = GlassFill.alpha / 2), disabledContentColor = Ink.copy(alpha = 0.4f),
        ),
        border = BorderStroke(1.dp, if (enabled) GlassBorder else GlassBorder.copy(alpha = GlassBorder.alpha / 2)),
    ) { Text(text, fontSize = 15.sp, fontWeight = FontWeight.Medium) }
}

/** Screen heading; the hierarchy comes from size and weight, never from a lighter colour. */
@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text, modifier.semantics { heading() },
        color = Ink, fontSize = 34.sp, fontWeight = FontWeight.ExtraLight,
    )
}
