package com.pokerassistant.ui.hand

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.domain.GameError
import com.pokerassistant.domain.HandResult
import com.pokerassistant.domain.Player
import com.pokerassistant.domain.PlayerStatus
import com.pokerassistant.domain.splitEvenly
import com.pokerassistant.ui.components.formatStack
import com.pokerassistant.ui.toMessageRes
import com.pokerassistant.ui.theme.Avatar
import com.pokerassistant.ui.theme.Background
import com.pokerassistant.ui.theme.BigBlindColor
import com.pokerassistant.ui.theme.ErrorColor
import com.pokerassistant.ui.theme.SurfaceBorder
import com.pokerassistant.ui.theme.SurfaceColor
import com.pokerassistant.ui.theme.TextMuted
import com.pokerassistant.ui.theme.TextPrimary

private const val MAX_DIGITS = 12

private fun digitsOnly(text: String) = text.filter { it in '0'..'9' }.take(MAX_DIGITS)

private fun amount(text: String) = text.toLongOrNull() ?: 0L

/**
 * End-of-hand entry in two steps: winners with their gain, then who paid. [onValidate] returns the domain errors
 * (empty when the result was accepted); [onSkip] ends the hand without chip changes, [onCancel] stays on the hand.
 * Only ACTIVE players are listed.
 */
@Composable
fun HandResultScreen(
    players: List<Player>,
    onValidate: (HandResult) -> List<GameError>,
    onSkip: () -> Unit,
    onCancel: () -> Unit,
) {
    val active = players.filter { it.status == PlayerStatus.ACTIVE }
    val gains = remember { mutableStateMapOf<Long, String>() } // winner id -> typed gain
    val payerIds = remember { mutableStateListOf<Long>() }
    val manualShares = remember { mutableStateMapOf<Long, String>() } // used once a share was edited by hand
    var manual by remember { mutableStateOf(false) }
    var payersStep by remember { mutableStateOf(false) }
    var errors by remember { mutableStateOf(emptyList<Int>()) }

    val total = gains.values.sumOf { amount(it) }
    val orderedPayers = active.map { it.id }.filter { it in payerIds }
    val autoShares = splitEvenly(total, orderedPayers)
    fun shareText(id: Long) = if (manual) manualShares[id].orEmpty() else (autoShares[id] ?: 0L).toString()
    val remaining = total - orderedPayers.sumOf { amount(shareText(it)) }

    fun toggleWinner(id: Long) {
        errors = emptyList()
        if (gains.remove(id) == null) {
            gains[id] = ""
            payerIds.remove(id)
            manualShares.remove(id)
        }
    }

    fun togglePayer(id: Long) {
        errors = emptyList()
        if (payerIds.remove(id)) manualShares.remove(id) else payerIds.add(id)
    }

    fun editShare(id: Long, text: String) {
        errors = emptyList()
        if (!manual) {
            orderedPayers.forEach { manualShares[it] = (autoShares[it] ?: 0L).toString() }
            manual = true
        }
        manualShares[id] = digitsOnly(text)
    }

    fun next() {
        errors = when {
            gains.isEmpty() -> listOf(R.string.hand_error_no_winner)
            gains.values.any { it.toLongOrNull() == null } -> listOf(R.string.hand_error_gain_missing)
            else -> emptyList()
        }
        if (errors.isEmpty()) payersStep = true
    }

    fun validate() {
        val result = HandResult(gains.mapValues { it.value.toLong() }, orderedPayers.associateWith { amount(shareText(it)) })
        errors = onValidate(result).map { it.toMessageRes() }
    }

    Column(Modifier.fillMaxSize().background(Background).safeDrawingPadding().padding(horizontal = 20.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(if (payersStep) R.string.hand_payers_title else R.string.hand_winners_title),
                modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
                color = TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold,
            )
            if (payersStep) {
                Text(stringResource(R.string.hand_total, formatStack(total)), color = TextMuted, fontSize = 14.sp)
                Text(
                    stringResource(R.string.hand_remaining, signed(remaining)),
                    modifier = Modifier.padding(bottom = 8.dp),
                    color = if (remaining == 0L) TextMuted else BigBlindColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                )
            }
            active.forEach { player ->
                if (!payersStep) {
                    val isWinner = player.id in gains
                    PlayerRow(player, isWinner, enabled = true) { toggleWinner(player.id) }
                    if (isWinner) {
                        AmountField(
                            stringResource(R.string.hand_gain_label, player.name), gains.getValue(player.id), "gain-${player.id}",
                        ) { errors = emptyList(); gains[player.id] = digitsOnly(it) }
                    }
                } else {
                    val isPayer = player.id in payerIds
                    PlayerRow(player, isPayer, enabled = player.id !in gains) { togglePayer(player.id) }
                    if (isPayer) {
                        AmountField(
                            stringResource(R.string.hand_share_label, player.name), shareText(player.id), "share-${player.id}",
                        ) { editShare(player.id, it) }
                    }
                }
            }
        }
        errors.forEach {
            Text(
                stringResource(it),
                modifier = Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                color = ErrorColor, fontSize = 14.sp,
            )
        }
        Button(
            onClick = { if (payersStep) validate() else next() },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(54.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = TextPrimary, contentColor = Background),
        ) {
            Text(
                stringResource(if (payersStep) R.string.hand_validate else R.string.hand_next),
                fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
            )
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            LinkButton(R.string.hand_cancel, onCancel)
            if (payersStep) LinkButton(R.string.hand_back) { errors = emptyList(); payersStep = false }
            LinkButton(R.string.hand_skip, onSkip)
        }
    }
}

private fun signed(value: Long) = if (value < 0) "-" + formatStack(-value) else formatStack(value)

@Composable
private fun LinkButton(@StringRes label: Int, onClick: () -> Unit) {
    TextButton(
        onClick, Modifier.heightIn(min = 48.dp), colors = ButtonDefaults.textButtonColors(contentColor = TextMuted),
    ) { Text(stringResource(label), fontSize = 14.sp, fontWeight = FontWeight.Medium) }
}

/** A tappable row: the whole row is one accessibility node (name, stack, checked state). */
@Composable
private fun PlayerRow(player: Player, selected: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).alpha(if (enabled) 1f else 0.45f)
            .background(if (selected) Avatar else SurfaceColor, shape)
            .border(1.dp, if (selected) TextPrimary else SurfaceBorder, shape)
            .toggleable(selected, enabled, Role.Checkbox) { onToggle() }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(player.name, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text(formatStack(player.stack), color = TextMuted, fontSize = 14.sp)
    }
}

@Composable
private fun AmountField(label: String, value: String, tag: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value, onChange,
        modifier = Modifier.fillMaxWidth().testTag(tag),
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, cursorColor = TextPrimary,
            focusedBorderColor = TextPrimary, unfocusedBorderColor = SurfaceBorder,
            focusedLabelColor = TextMuted, unfocusedLabelColor = TextMuted,
        ),
    )
}
