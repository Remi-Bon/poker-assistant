package com.pokerassistant.ui.components

import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pokerassistant.R
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.blindGradient

enum class Suit(val symbol: String, @StringRes val nameRes: Int, val red: Boolean) {
    SPADES("♠", R.string.card_suit_spades, false),
    HEARTS("♥", R.string.card_suit_hearts, true),
    DIAMONDS("♦", R.string.card_suit_diamonds, true),
    CLUBS("♣", R.string.card_suit_clubs, false),
}

/** [rank] is one of A K Q J 10 9 8 7 6 5 4 3 2. */
data class CardFace(val rank: String, val suit: Suit)

fun CardFace.description(res: Resources): String {
    val name = when (rank) {
        "A" -> res.getString(R.string.card_rank_ace)
        "K" -> res.getString(R.string.card_rank_king)
        "Q" -> res.getString(R.string.card_rank_queen)
        "J" -> res.getString(R.string.card_rank_jack)
        else -> rank
    }
    return res.getString(R.string.card_description, name, res.getString(suit.nameRes))
}

enum class CardSize(val width: Dp, val height: Dp) {
    Normal(40.dp, 56.dp),
    Small(30.dp, 42.dp),
}

private val CardRed = Color(0xFFE5586B)
private val CardBlack = Color(0xFF1C1C28)
private val CardShape = RoundedCornerShape(6.dp)

/** White drawn card; [face] null draws the back, framed in the chip color of [levelIndex]. */
@Composable
fun PlayingCard(
    face: CardFace?,
    modifier: Modifier = Modifier,
    size: CardSize = CardSize.Normal,
    dimmed: Boolean = false,
    levelIndex: Int = 0,
) {
    val scale = size.width / CardSize.Normal.width
    LocalConfiguration.current // re-read the resources when the language changes
    val res = LocalContext.current.resources
    val description = face?.description(res) ?: res.getString(R.string.card_face_down)
    val density = LocalDensity.current
    fun sp(v: Float) = with(density) { (v * scale).dp.toSp() }
    val base = modifier
        .size(size.width, size.height)
        .then(if (dimmed) Modifier.alpha(0.4f) else Modifier.shadow(2.dp, CardShape, clip = false, ambientColor = Ink.copy(alpha = 0.2f)))
        .background(Color.White, CardShape)
        .clearAndSetSemantics { contentDescription = description }
    if (face == null) {
        Box(base.padding(4.dp * scale).border(2.dp * scale, blindGradient(levelIndex).chip, RoundedCornerShape(4.dp)))
        return
    }
    val color = if (face.suit.red) CardRed else CardBlack
    Box(base) {
        Text(
            "${face.rank}\n${face.suit.symbol}",
            Modifier.align(Alignment.TopStart).padding(start = 5.dp * scale, top = 3.dp * scale),
            color = color,
            style = TextStyle(fontSize = sp(11f), lineHeight = sp(11.5f), fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
        )
        Text(
            face.suit.symbol,
            Modifier.align(Alignment.Center).padding(top = 7.dp * scale),
            color = color,
            style = TextStyle(fontSize = sp(23f), fontWeight = FontWeight.SemiBold),
        )
    }
}
