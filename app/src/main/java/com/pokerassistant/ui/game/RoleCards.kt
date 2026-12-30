package com.pokerassistant.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.domain.Game
import com.pokerassistant.domain.Player
import com.pokerassistant.domain.levelAt
import com.pokerassistant.ui.components.GlassCard
import com.pokerassistant.ui.components.PlayerAvatar
import com.pokerassistant.ui.components.formatStack
import com.pokerassistant.ui.theme.BigBlindDot
import com.pokerassistant.ui.theme.DealerDot
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.SmallBlindDot

/** One role card: [amount] is the blind to post, null for the dealer alone. */
data class RoleCardModel(val caption: String, val player: Player, val amount: Long?)

/** Dealer, small blind, big blind; heads-up the dealer is also the small blind, so one card carries both. */
@Composable
internal fun roleCardsOf(game: Game): List<RoleCardModel> {
    val roles = game.roles
    val level = game.settings.levelAt(game.handNumber)
    fun player(id: Long) = game.players.firstOrNull { it.id == id }
    val cards = if (roles.dealerId == roles.smallBlindId) {
        listOf(Triple(R.string.role_dealer_small_blind_caption, roles.dealerId, level.smallBlind))
    } else {
        listOf(
            Triple(R.string.role_dealer_caption, roles.dealerId, null),
            Triple(R.string.role_small_blind_caption, roles.smallBlindId, level.smallBlind),
        )
    } + Triple(R.string.role_big_blind_caption, roles.bigBlindId, level.bigBlind)
    return cards.mapNotNull { (caption, id, amount) -> player(id)?.let { RoleCardModel(stringResource(caption), it, amount) } }
}

@Composable
internal fun RoleCards(game: Game) {
    val roles = game.roles
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        roleCardsOf(game).forEach { card ->
            val dots = buildList {
                if (card.player.id == roles.dealerId) add(DealerDot)
                if (card.player.id == roles.smallBlindId) add(SmallBlindDot)
                if (card.player.id == roles.bigBlindId) add(BigBlindDot)
            }
            RoleCard(card, dots)
        }
    }
}

/** A single merged node, so TalkBack reads the caption, the name and the amount together. */
@Composable
private fun RoleCard(card: RoleCardModel, dots: List<Color>) {
    GlassCard(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            PlayerAvatar(card.player, 42.dp, Modifier.clearAndSetSemantics {})
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    dots.forEach { RoleDot(it, Modifier.padding(end = 6.dp)) }
                    Text(
                        card.caption, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        letterSpacing = 0.1.em, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    card.player.name, color = Ink, fontSize = 19.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (card.amount != null) {
                Text(
                    formatStack(card.amount), Modifier.padding(start = 8.dp),
                    color = Ink, fontSize = 26.sp, fontWeight = FontWeight.ExtraLight, maxLines = 1, softWrap = false,
                )
            }
        }
    }
}

/** Role color dot; an ink ring keeps every dot (the white dealer one above all) readable on the pastel gradient. */
@Composable
internal fun RoleDot(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(8.dp).background(color, CircleShape).border(1.5.dp, Ink.copy(alpha = 0.4f), CircleShape))
}
