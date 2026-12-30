package com.pokerassistant.ui.manage

import androidx.annotation.StringRes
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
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
import com.pokerassistant.domain.handsBeforeRebuy
import com.pokerassistant.ui.components.fadingVerticalScroll
import com.pokerassistant.domain.winner
import com.pokerassistant.ui.DialogContainer
import com.pokerassistant.ui.InkButton
import com.pokerassistant.ui.components.GlassButton
import com.pokerassistant.ui.components.GlassCard
import com.pokerassistant.ui.components.PlayerAvatar
import com.pokerassistant.ui.components.PrimaryButton
import com.pokerassistant.ui.components.ScreenTitle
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
private val NameErrors = listOf(R.string.error_name_blank, R.string.error_name_duplicate, R.string.error_name_too_long)

// The status and stack pills line up under the name: row start padding + avatar + gap.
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
    onSetStack: (Long, Long) -> List<GameError>,
    onMove: (Long, Int) -> List<GameError>,
    onBack: () -> Unit,
    onRebuy: (Long) -> List<GameError> = { emptyList() },
) {
    var errors by remember { mutableStateOf(emptyList<Int>()) }
    var stackEdited by remember { mutableStateOf<Player?>(null) } // player whose stack dialog is open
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
                    chipTracking = game.settings.chipTrackingEnabled, canEliminate = game.winner == null,
                    onToggle = { run(onSetStatus(player.id, it)) },
                    onEditStack = { stackEdited = player },
                    onMove = { run(onMove(player.id, i + it)) },
                    rebuysEnabled = game.settings.rebuysEnabled, rebuyWait = game.handsBeforeRebuy(player),
                    onRebuy = { run(onRebuy(player.id)) },
                )
            }
            AddPlayerForm(game, errors) { name, after, stack -> run(onAdd(name, after, stack)) }
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            ErrorLines(errors)
            BackButton(onBack)
        }
    }
    stackEdited?.let { player ->
        StackDialog(
            player, game.settings.startingStack, onDismiss = { stackEdited = null },
            onConfirm = { stackEdited = null; run(onSetStack(player.id, it)) },
        )
    }
}

/** New stack of [player]; an eliminated player is offered [startingStack] again. */
@Composable
private fun StackDialog(player: Player, startingStack: Long, onDismiss: () -> Unit, onConfirm: (Long) -> Unit) {
    val rebuy = player.status == PlayerStatus.ELIMINATED
    var text by remember { mutableStateOf((if (rebuy) startingStack else player.stack).toString()) }
    val stack = text.toLongOrNull()?.takeIf { it > 0 }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (rebuy) R.string.players_rebuy_description else R.string.players_edit_stack_description, player.name)) },
        text = {
            GlassTextField(
                text, { text = digitsOnly(it) }, stringResource(R.string.players_add_stack),
                Modifier.fillMaxWidth().testTag("edit-stack"), KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        },
        confirmButton = {
            TextButton({ stack?.let(onConfirm) }, enabled = stack != null, colors = InkButton) { Text(stringResource(R.string.settings_save)) }
        },
        dismissButton = { TextButton(onDismiss, colors = InkButton) { Text(stringResource(R.string.hand_cancel)) } },
        containerColor = DialogContainer,
        titleContentColor = Ink,
    )
}

/** Small pill of a player row; [description] names the player for TalkBack. */
@Composable
private fun RowPill(@StringRes label: Int, @StringRes description: Int, name: String, enabled: Boolean = true, onClick: () -> Unit) {
    val text = stringResource(description, name)
    GlassButton(stringResource(label), onClick, Modifier.semantics { contentDescription = text }, enabled)
}

/** With [rebuysEnabled], an eliminated player comes back by the rules only: [rebuyWait] is `Game.handsBeforeRebuy`. */
@Composable
private fun PlayerRow(
    player: Player, canMoveUp: Boolean, canMoveDown: Boolean, chipTracking: Boolean, canEliminate: Boolean,
    onToggle: (PlayerStatus) -> Unit, onEditStack: () -> Unit, onMove: (Int) -> Unit,
    rebuysEnabled: Boolean, rebuyWait: Int?, onRebuy: () -> Unit,
) {
    val eliminated = player.status == PlayerStatus.ELIMINATED
    val stack = formatStack(player.stack)
    val detail = when (player.status) {
        PlayerStatus.ACTIVE -> stack
        PlayerStatus.ABSENT -> stringResource(R.string.players_stack_status, stack, stringResource(R.string.players_status_absent))
        PlayerStatus.ELIMINATED ->
            stringResource(
                R.string.players_stack_status, stack,
                when {
                    !rebuysEnabled || rebuyWait == 0 -> stringResource(R.string.players_status_eliminated)
                    rebuyWait == null -> stringResource(R.string.players_no_rebuy)
                    else -> pluralStringResource(R.plurals.players_rebuy_wait, rebuyWait, rebuyWait)
                },
            )
    }
    GlassCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = RowStartPadding, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // One accessibility node per player (name, stack, status; the decorative initial is cleared). Absent and eliminated players
            // dim the avatar only: the text must stay readable.
            Row(Modifier.weight(1f).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
                PlayerAvatar(player, AvatarSize, Modifier.clearAndSetSemantics {}, dimmed = player.status != PlayerStatus.ACTIVE)
                Column(Modifier.weight(1f).padding(start = AvatarGap)) {
                    Text(
                        player.name, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Medium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        textDecoration = if (eliminated) TextDecoration.LineThrough else null,
                    )
                    Text(detail, color = InkSoft, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            RowButton(R.string.setup_move_up, R.string.setup_move_up_glyph, player.name, canMoveUp) { onMove(-1) }
            RowButton(R.string.setup_move_down, R.string.setup_move_down_glyph, player.name, canMoveDown) { onMove(1) }
        }
        // Second line: the pills, so that long names and stacks keep the width of the first line.
        // Tracked chips decide who is out (rebuy to come back); without them it is set by hand.
        Row(
            Modifier.padding(start = RowStartPadding + AvatarSize + AvatarGap, bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (player.status) {
                PlayerStatus.ACTIVE -> RowPill(R.string.players_set_absent, R.string.players_set_absent_description, player.name) {
                    onToggle(PlayerStatus.ABSENT)
                }
                PlayerStatus.ABSENT -> RowPill(R.string.players_set_present, R.string.players_set_present_description, player.name) {
                    onToggle(PlayerStatus.ACTIVE)
                }
                PlayerStatus.ELIMINATED -> Unit
            }
            if (eliminated && rebuysEnabled) {
                RowPill(R.string.players_rebuy, R.string.players_rebuy_description, player.name, rebuyWait == 0, onRebuy)
            }
            when {
                chipTracking && eliminated && rebuysEnabled -> Unit
                chipTracking && eliminated ->
                    RowPill(R.string.players_rebuy, R.string.players_rebuy_description, player.name, onClick = onEditStack)
                chipTracking ->
                    RowPill(R.string.players_add_stack, R.string.players_edit_stack_description, player.name, onClick = onEditStack)
                eliminated -> RowPill(R.string.players_reinstate, R.string.players_reinstate_description, player.name) {
                    onToggle(PlayerStatus.ACTIVE)
                }
                else -> RowPill(R.string.players_eliminate, R.string.players_eliminate_description, player.name, canEliminate) {
                    onToggle(PlayerStatus.ELIMINATED)
                }
            }
        }
    }
}

@Composable
private fun AddPlayerForm(game: Game, errors: List<Int>, onAdd: (name: String, afterPlayerId: Long, stack: Long) -> Boolean) {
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
                Modifier.fillMaxWidth().testTag("add-name"), isError = errors.any { it in NameErrors },
            )
            GlassTextField(
                stack, { stack = digitsOnly(it) }, stringResource(R.string.players_add_stack),
                Modifier.fillMaxWidth().testTag("add-stack"), KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = R.string.error_stack_not_positive in errors,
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
                            .padding(horizontal = 16.dp).wrapContentHeight()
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
