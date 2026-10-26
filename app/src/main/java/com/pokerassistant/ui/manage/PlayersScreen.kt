package com.pokerassistant.ui.manage

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.domain.Game
import com.pokerassistant.domain.GameError
import com.pokerassistant.domain.Player
import com.pokerassistant.domain.PlayerStatus
import com.pokerassistant.ui.components.fadingVerticalScroll
import com.pokerassistant.ui.components.GlassButton
import com.pokerassistant.ui.components.GlassCard
import com.pokerassistant.ui.components.PlayerAvatar
import com.pokerassistant.ui.components.PrimaryButton
import com.pokerassistant.ui.components.ScreenTitle
import com.pokerassistant.ui.components.dim
import com.pokerassistant.ui.components.formatStack
import com.pokerassistant.ui.components.GlassTextField
import com.pokerassistant.ui.setup.RowButton
import com.pokerassistant.ui.components.digitsOnly
import com.pokerassistant.ui.theme.ErrorInk
import com.pokerassistant.ui.theme.GlassBorder
import com.pokerassistant.ui.theme.GlassFill
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.InkSoft
import com.pokerassistant.ui.theme.OnInk
import com.pokerassistant.ui.toMessageRes

private const val MAX_NAME_LENGTH = 16

// The Absent / Present pill lines up under the name: row start padding + avatar + gap.
private val RowStartPadding = 12.dp
private val AvatarSize = 36.dp
private val AvatarGap = 10.dp

/**
 * Roster editing between hands. Stateless w.r.t. the game: the caller passes the updated [game] back after each
 * successful callback; a callback returns the domain errors (empty when accepted), shown at the bottom.
 */
@Composable
fun PlayersScreen(
    game: Game,
    onAdd: (name: String, afterPlayerId: Long, stack: Long) -> List<GameError>,
    onSetStatus: (Long, PlayerStatus) -> List<GameError>,
    onMove: (Long, Int) -> List<GameError>,
    onBack: () -> Unit,
) {
    var errors by remember { mutableStateOf(emptyList<Int>()) }
    fun run(result: List<GameError>) = result.also { errors = it.map { e -> e.toMessageRes() }.distinct() }.isEmpty()

    // The gradient is drawn by the app root: no background here.
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Column(
            Modifier.weight(1f).fadingVerticalScroll(rememberScrollState()).padding(horizontal = 20.dp), // inside the fade layer: side shadows are not clipped
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ScreenTitle(stringResource(R.string.players_title), Modifier.padding(top = 26.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.players_banner), modifier = Modifier.padding(12.dp), color = InkSoft, fontSize = 14.sp)
            }
            game.players.forEachIndexed { i, player ->
                PlayerRow(
                    player, canMoveUp = i > 0, canMoveDown = i < game.players.lastIndex,
                    onToggle = { run(onSetStatus(player.id, it)) },
                    onMove = { run(onMove(player.id, i + it)) },
                )
            }
            AddPlayerForm(game) { name, after, stack -> run(onAdd(name, after, stack)) }
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            ErrorLines(errors)
            BackButton(onBack)
        }
    }
}

@Composable
private fun PlayerRow(
    player: Player, canMoveUp: Boolean, canMoveDown: Boolean, onToggle: (PlayerStatus) -> Unit, onMove: (Int) -> Unit,
) {
    val eliminated = player.status == PlayerStatus.ELIMINATED
    val stack = formatStack(player.stack)
    val detail = when (player.status) {
        PlayerStatus.ACTIVE -> stack
        PlayerStatus.ABSENT -> stringResource(R.string.players_stack_status, stack, stringResource(R.string.players_status_absent))
        PlayerStatus.ELIMINATED ->
            stringResource(R.string.players_stack_status, stack, stringResource(R.string.players_status_eliminated))
    }
    GlassCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = RowStartPadding, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // One accessibility node per player (name, stack, status; the decorative initial is cleared). Absent and eliminated players
            // dim the avatar and the name only: the status word must stay readable.
            val dim = if (player.status == PlayerStatus.ACTIVE) Modifier else Modifier.dim()
            Row(Modifier.weight(1f).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
                PlayerAvatar(player, AvatarSize, Modifier.clearAndSetSemantics {}, dimmed = player.status != PlayerStatus.ACTIVE)
                Column(Modifier.weight(1f).padding(start = AvatarGap)) {
                    Text(
                        player.name, modifier = dim, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Medium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        textDecoration = if (eliminated) TextDecoration.LineThrough else null,
                    )
                    Text(detail, color = InkSoft, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            RowButton(R.string.setup_move_up, R.string.setup_move_up_glyph, player.name, canMoveUp) { onMove(-1) }
            RowButton(R.string.setup_move_down, R.string.setup_move_down_glyph, player.name, canMoveDown) { onMove(1) }
        }
        // Second line: the Absent / Present pill, so that long names and stacks keep the width of the first line.
        if (!eliminated) {
            val absent = player.status == PlayerStatus.ABSENT
            val description = stringResource(
                if (absent) R.string.players_set_present_description else R.string.players_set_absent_description, player.name,
            )
            GlassButton(
                stringResource(if (absent) R.string.players_set_present else R.string.players_set_absent),
                { onToggle(if (absent) PlayerStatus.ACTIVE else PlayerStatus.ABSENT) },
                Modifier.padding(start = RowStartPadding + AvatarSize + AvatarGap, bottom = 10.dp).semantics { contentDescription = description },
            )
        }
    }
}

@Composable
private fun AddPlayerForm(game: Game, onAdd: (name: String, afterPlayerId: Long, stack: Long) -> Boolean) {
    val startingStack = game.settings.startingStack.toString()
    var name by remember { mutableStateOf("") }
    var stack by remember(startingStack) { mutableStateOf(startingStack) }
    var after by remember { mutableStateOf<Long?>(null) }
    val afterId = after ?: game.players.last().id

    GlassCard(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.players_add_title), color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            GlassTextField(
                name, { name = it.take(MAX_NAME_LENGTH) }, stringResource(R.string.players_add_name),
                Modifier.fillMaxWidth().testTag("add-name"),
            )
            GlassTextField(
                stack, { stack = digitsOnly(it) }, stringResource(R.string.players_add_stack),
                Modifier.fillMaxWidth().testTag("add-stack"), KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            Text(stringResource(R.string.players_add_after), color = InkSoft, fontSize = 14.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                game.players.forEach { player ->
                    val selected = player.id == afterId
                    Text(
                        player.name,
                        modifier = Modifier.heightIn(min = 48.dp)
                            .background(if (selected) Ink else GlassFill, CircleShape)
                            .border(1.dp, if (selected) Ink else GlassBorder, CircleShape)
                            .selectable(selected, role = Role.RadioButton, onClick = { after = player.id })
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("after-${player.id}"),
                        color = if (selected) OnInk else Ink, fontSize = 14.sp,
                    )
                }
            }
            PrimaryButton(
                stringResource(R.string.players_add_button),
                {
                    if (onAdd(name.trim(), afterId, stack.toLongOrNull() ?: 0L)) {
                        name = ""
                        stack = startingStack
                    }
                },
                Modifier.fillMaxWidth().padding(top = 4.dp),
            )
        }
    }
}

@Composable
internal fun ErrorLines(errors: List<Int>) {
    errors.forEach {
        Text(
            stringResource(it),
            modifier = Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
            color = ErrorInk, fontSize = 14.sp,
        )
    }
}

@Composable
internal fun BackButton(onBack: () -> Unit) {
    GlassButton(stringResource(R.string.manage_back), onBack, Modifier.fillMaxWidth().padding(vertical = 12.dp))
}
