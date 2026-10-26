package com.pokerassistant.ui.hand

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.domain.GameError
import com.pokerassistant.domain.HandResult
import com.pokerassistant.domain.Player
import com.pokerassistant.domain.PlayerStatus
import com.pokerassistant.domain.splitEvenly
import com.pokerassistant.ui.components.GlassCard
import com.pokerassistant.ui.components.GlassShape
import com.pokerassistant.ui.components.PlayerAvatar
import com.pokerassistant.ui.components.dim
import com.pokerassistant.ui.components.fadingVerticalScroll
import com.pokerassistant.ui.components.PrimaryButton
import com.pokerassistant.ui.components.ScreenTitle
import com.pokerassistant.ui.components.formatStack
import com.pokerassistant.ui.components.GlassTextField
import com.pokerassistant.ui.components.digitsOnly
import com.pokerassistant.ui.theme.ErrorInk
import com.pokerassistant.ui.theme.GlassBorder
import com.pokerassistant.ui.theme.GlassFill
import com.pokerassistant.ui.theme.GlassFillStrong
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.InkSoft
import com.pokerassistant.ui.toMessageRes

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

    // The gradient is drawn by the app root: no background here.
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Column(
            Modifier.weight(1f).fadingVerticalScroll(rememberScrollState()).padding(horizontal = 20.dp), // inside the fade layer: side shadows are not clipped
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ScreenTitle(
                stringResource(if (payersStep) R.string.hand_payers_title else R.string.hand_winners_title),
                Modifier.padding(top = 26.dp, bottom = 8.dp),
            )
            if (payersStep) {
                Text(stringResource(R.string.hand_total, formatStack(total)), color = InkSoft, fontSize = 14.sp)
                Text(
                    stringResource(R.string.hand_remaining, signed(remaining)),
                    modifier = Modifier.padding(bottom = 8.dp),
                    color = if (remaining == 0L) InkSoft else ErrorInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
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
        Column(Modifier.padding(horizontal = 20.dp)) {
            errors.forEach {
                Text(
                    stringResource(it),
                    modifier = Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    color = ErrorInk, fontSize = 14.sp,
                )
            }
            PrimaryButton(
                stringResource(if (payersStep) R.string.hand_validate else R.string.hand_next),
                { if (payersStep) validate() else next() },
                Modifier.fillMaxWidth().padding(top = 12.dp),
            )
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                LinkButton(R.string.hand_cancel, onCancel)
                if (payersStep) LinkButton(R.string.hand_back) { errors = emptyList(); payersStep = false }
                LinkButton(R.string.hand_skip, onSkip)
            }
        }
    }
}

private fun signed(value: Long) = if (value < 0) "-" + formatStack(-value) else formatStack(value)

@Composable
private fun LinkButton(@StringRes label: Int, onClick: () -> Unit) {
    TextButton(
        onClick, Modifier.heightIn(min = 48.dp), colors = ButtonDefaults.textButtonColors(contentColor = InkSoft),
    ) { Text(stringResource(label), fontSize = 14.sp, fontWeight = FontWeight.Medium) }
}

/** A tappable glass card: the whole row is one accessibility node (name, stack, checked state). */
@Composable
private fun PlayerRow(player: Player, selected: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    GlassCard(
        Modifier.fillMaxWidth().heightIn(min = 56.dp),
        // Disabled rows (a winner cannot also pay) dim the glass, the avatar (opaque) and the name; the stack keeps full contrast.
        fill = if (selected) GlassFillStrong else if (enabled) GlassFill else GlassFill.copy(alpha = 0.18f),
        borderColor = if (selected) Ink else if (enabled) GlassBorder else GlassBorder.copy(alpha = GlassBorder.alpha * 0.5f),
    ) {
        // Clipped to the card shape so the ripple does not spill over the rounded corners (a clip on the card itself would cut its shadow).
        Row(
            Modifier.fillMaxWidth().clip(GlassShape).toggleable(selected, enabled, Role.Checkbox) { onToggle() }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val dim = if (enabled) Modifier else Modifier.dim()
            PlayerAvatar(player, 36.dp, Modifier.clearAndSetSemantics {}, dimmed = !enabled)
            Text(
                player.name, Modifier.weight(1f).then(dim).padding(horizontal = 10.dp),
                color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(formatStack(player.stack), color = InkSoft, fontSize = 14.sp, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun AmountField(label: String, value: String, tag: String, onChange: (String) -> Unit) {
    GlassTextField(value, onChange, label, Modifier.fillMaxWidth().testTag(tag), KeyboardOptions(keyboardType = KeyboardType.Number))
}
