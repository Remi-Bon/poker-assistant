package com.pokerassistant.ui.game

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.domain.Game
import com.pokerassistant.domain.PlayerStatus
import com.pokerassistant.ui.components.PlayerAvatar
import com.pokerassistant.ui.components.formatStack
import com.pokerassistant.ui.theme.BigBlindDot
import com.pokerassistant.ui.theme.DealerDot
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.SmallBlindDot

private val AvatarSize = 28.dp
private val MinItemWidth = 56.dp

/** Every player in seat order, linked by a line; scrolls sideways when the items do not fit. */
@Composable
internal fun OrderStrip(game: Game, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val itemWidth = maxOf(maxWidth / game.players.size, MinItemWidth)
        Row(
            Modifier.testTag("order-strip").horizontalScroll(rememberScrollState()),
        ) {
            val roles = game.roles
            game.players.forEachIndexed { index, player ->
                val dots = buildList {
                    if (player.id == roles.dealerId) add(DealerDot)
                    if (player.id == roles.smallBlindId) add(SmallBlindDot)
                    if (player.id == roles.bigBlindId) add(BigBlindDot)
                }
                val active = player.status == PlayerStatus.ACTIVE
                // Only the avatar is dimmed: the text must stay readable from across the table.
                val status = when (player.status) {
                    PlayerStatus.ACTIVE -> null
                    PlayerStatus.ABSENT -> stringResource(R.string.players_status_absent)
                    PlayerStatus.ELIMINATED -> stringResource(R.string.players_status_eliminated)
                }
                // The connector is drawn per item, behind the avatars, so that items of different widths stay linked.
                Box(
                    Modifier.drawBehind {
                        val y = AvatarSize.toPx() / 2
                        val x = size.width / 2
                        val from = if (index == 0) x else 0f
                        val to = if (index == game.players.lastIndex) x else size.width
                        drawLine(Ink.copy(alpha = 0.15f), Offset(from, y), Offset(to, y), 2.dp.toPx())
                    },
                ) {
                    Column(
                        // An item may grow past [itemWidth] so that a long stack is never cut; names still ellipsize.
                        Modifier.widthIn(min = itemWidth).semantics(mergeDescendants = true) { if (status != null) stateDescription = status },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box {
                            PlayerAvatar(player, AvatarSize, Modifier.clearAndSetSemantics {}, dimmed = !active)
                            Row(
                                Modifier.align(Alignment.BottomEnd).offset(4.dp, 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(1.dp),
                            ) { dots.forEach { RoleDot(it) } }
                        }
                        Text(
                            player.name, Modifier.widthIn(max = itemWidth).padding(top = 4.dp, start = 2.dp, end = 2.dp),
                            color = Ink, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                            textDecoration = if (player.status == PlayerStatus.ELIMINATED) TextDecoration.LineThrough else null,
                            fontStyle = if (player.status == PlayerStatus.ABSENT) FontStyle.Italic else null,
                        )
                        if (game.settings.chipTrackingEnabled) {
                            Text(formatStack(player.stack), Modifier.padding(horizontal = 3.dp), color = Ink, fontSize = 13.sp, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}
