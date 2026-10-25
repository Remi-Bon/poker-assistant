package com.pokerassistant.ui.manage

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.domain.Game
import com.pokerassistant.domain.GameError
import com.pokerassistant.domain.Player
import com.pokerassistant.domain.PlayerStatus
import com.pokerassistant.ui.components.formatStack
import com.pokerassistant.ui.setup.RowButton
import com.pokerassistant.ui.setup.digitsOnly
import com.pokerassistant.ui.setup.fieldColors
import com.pokerassistant.ui.theme.Avatar
import com.pokerassistant.ui.theme.Background
import com.pokerassistant.ui.theme.ErrorColor
import com.pokerassistant.ui.theme.SurfaceColor
import com.pokerassistant.ui.theme.TextMuted
import com.pokerassistant.ui.theme.TextPrimary
import com.pokerassistant.ui.toMessageRes

private const val MAX_NAME_LENGTH = 16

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

    Column(Modifier.fillMaxSize().background(Background).safeDrawingPadding().padding(horizontal = 20.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.players_title),
                modifier = Modifier.padding(top = 24.dp),
                color = TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold,
            )
            Text(
                stringResource(R.string.players_banner),
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(14.dp))
                    .background(SurfaceColor).padding(12.dp),
                color = TextMuted, fontSize = 14.sp,
            )
            game.players.forEachIndexed { i, player ->
                PlayerRow(
                    player, canMoveUp = i > 0, canMoveDown = i < game.players.lastIndex,
                    onToggle = { run(onSetStatus(player.id, it)) },
                    onMove = { run(onMove(player.id, i + it)) },
                )
            }
            AddPlayerForm(game) { name, after, stack -> run(onAdd(name, after, stack)) }
        }
        ErrorLines(errors)
        BackButton(onBack)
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
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).alpha(if (player.status == PlayerStatus.ACTIVE) 1f else 0.6f),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                player.name, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium,
                textDecoration = if (eliminated) TextDecoration.LineThrough else null,
            )
            Text(detail, color = TextMuted, fontSize = 13.sp)
        }
        if (!eliminated) {
            val absent = player.status == PlayerStatus.ABSENT
            val description = stringResource(
                if (absent) R.string.players_set_present_description else R.string.players_set_absent_description, player.name,
            )
            TextButton(
                { onToggle(if (absent) PlayerStatus.ACTIVE else PlayerStatus.ABSENT) },
                Modifier.heightIn(min = 48.dp).semantics { contentDescription = description },
                colors = ButtonDefaults.textButtonColors(contentColor = TextPrimary),
            ) { Text(stringResource(if (absent) R.string.players_set_present else R.string.players_set_absent), fontSize = 14.sp) }
        }
        RowButton(R.string.setup_move_up, R.string.setup_move_up_glyph, player.name, canMoveUp) { onMove(-1) }
        RowButton(R.string.setup_move_down, R.string.setup_move_down_glyph, player.name, canMoveDown) { onMove(1) }
    }
}

@Composable
private fun AddPlayerForm(game: Game, onAdd: (name: String, afterPlayerId: Long, stack: Long) -> Boolean) {
    val startingStack = game.settings.startingStack.toString()
    var name by remember { mutableStateOf("") }
    var stack by remember(startingStack) { mutableStateOf(startingStack) }
    var after by remember { mutableStateOf<Long?>(null) }
    val afterId = after ?: game.players.last().id

    Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.players_add_title), color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        OutlinedTextField(
            name, { name = it.take(MAX_NAME_LENGTH) },
            modifier = Modifier.fillMaxWidth().testTag("add-name"),
            label = { Text(stringResource(R.string.players_add_name)) },
            singleLine = true, shape = RoundedCornerShape(14.dp), colors = fieldColors(),
        )
        OutlinedTextField(
            stack, { stack = digitsOnly(it) },
            modifier = Modifier.fillMaxWidth().testTag("add-stack"),
            label = { Text(stringResource(R.string.players_add_stack)) },
            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(14.dp), colors = fieldColors(),
        )
        Text(stringResource(R.string.players_add_after), color = TextMuted, fontSize = 14.sp)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            game.players.forEach { player ->
                val selected = player.id == afterId
                Text(
                    player.name,
                    modifier = Modifier.heightIn(min = 48.dp).clip(CircleShape)
                        .background(if (selected) TextPrimary else Avatar)
                        .selectable(selected, role = Role.RadioButton, onClick = { after = player.id })
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("after-${player.id}"),
                    color = if (selected) Background else TextPrimary, fontSize = 14.sp,
                )
            }
        }
        TextButton(
            {
                if (onAdd(name.trim(), afterId, stack.toLongOrNull() ?: 0L)) {
                    name = ""
                    stack = startingStack
                }
            },
            Modifier.heightIn(min = 48.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = TextPrimary),
        ) { Text(stringResource(R.string.players_add_button), fontSize = 14.sp, fontWeight = FontWeight.Medium) }
    }
}

@Composable
internal fun ErrorLines(errors: List<Int>) {
    errors.forEach {
        Text(
            stringResource(it),
            modifier = Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
            color = ErrorColor, fontSize = 14.sp,
        )
    }
}

@Composable
internal fun BackButton(onBack: () -> Unit) {
    Button(
        onBack,
        Modifier.fillMaxWidth().padding(vertical = 12.dp).heightIn(min = 54.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = Avatar, contentColor = TextPrimary),
    ) { Text(stringResource(R.string.manage_back), fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
}
