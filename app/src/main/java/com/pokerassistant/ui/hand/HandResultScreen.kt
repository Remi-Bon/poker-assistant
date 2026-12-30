package com.pokerassistant.ui.hand

import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.pokerassistant.share.HandReport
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
import com.pokerassistant.ui.DialogContainer
import com.pokerassistant.ui.InkButton
import com.pokerassistant.ui.toMessageRes

private fun amount(text: String) = text.toLongOrNull() ?: 0L

/**
 * End-of-hand entry in two steps: winners with their gain, then who paid. [onValidate] returns the domain errors
 * (empty when the result was accepted); [onSkip] ends the hand without chip changes, once confirmed; [onCancel] stays on the hand.
 * Only ACTIVE players are listed.
 *
 * [blinds] (player id -> blind posted) are counted for their losers: those players start as payers of their blind only.
 * Tapping one makes them an ordinary payer, who shares what is left; a second tap removes them.
 *
 * [reports] (player id -> what they announced from their phone) fill the form as they arrive; everything stays editable.
 */
@Composable
fun HandResultScreen(
    players: List<Player>,
    onValidate: (HandResult) -> List<GameError>,
    onSkip: () -> Unit,
    onCancel: () -> Unit,
    blinds: Map<Long, Long> = emptyMap(),
    reports: Map<Long, HandReport> = emptyMap(),
) {
    val active = players.filter { it.status == PlayerStatus.ACTIVE }
    val gains = remember { mutableStateMapOf<Long, String>() } // winner id -> typed gain
    val payerIds = remember { mutableStateListOf<Long>() }
    val blindOnly = remember { mutableStateListOf<Long>() } // payers of their blind and nothing more
    var blindsCountedFor by remember { mutableStateOf<Set<Long>?>(null) } // winners at that time
    val announcedShares = remember { mutableStateMapOf<Long, Long>() } // payers who announced their amount themselves
    val appliedReports = remember { mutableMapOf<Long, HandReport>() }
    val manualShares = remember { mutableStateMapOf<Long, String>() } // used once a share was edited by hand
    var manual by remember { mutableStateOf(false) }
    var confirmSkip by remember { mutableStateOf(false) }
    var payersStep by remember { mutableStateOf(false) }
    var errors by remember { mutableStateOf(emptyList<Int>()) }

    val total = gains.values.sumOf { amount(it) }
    val orderedPayers = active.map { it.id }.filter { it in payerIds }
    val autoShares = buildMap {
        putAll(announcedShares)
        var left = maxOf(total - announcedShares.values.sum(), 0)
        active.filter { it.id in blindOnly }.forEach {
            val share = minOf(blinds.getValue(it.id), it.stack, left)
            put(it.id, share)
            left -= share
        }
        putAll(splitEvenly(left, orderedPayers - blindOnly - announcedShares.keys))
    }
    fun shareText(id: Long) = if (manual) manualShares[id].orEmpty() else (autoShares[id] ?: 0L).toString()
    val remaining = total - orderedPayers.sumOf { amount(shareText(it)) }

    fun toggleWinner(id: Long) {
        errors = emptyList()
        if (gains.remove(id) == null) {
            gains[id] = ""
            payerIds.remove(id)
            blindOnly.remove(id)
            announcedShares.remove(id)
            manualShares.remove(id)
        }
    }

    fun togglePayer(id: Long) {
        errors = emptyList()
        if (blindOnly.remove(id)) return
        announcedShares.remove(id)
        if (payerIds.remove(id)) manualShares.remove(id) else payerIds.add(id)
    }

    fun editShare(id: Long, text: String) {
        errors = emptyList()
        if (!manual) {
            orderedPayers.forEach { manualShares[it] = (autoShares[it] ?: 0L).toString() }
            manual = true
            blindOnly.clear() // every share is free text from now on
            announcedShares.clear()
        }
        manualShares[id] = digitsOnly(text)
    }

    fun apply(report: HandReport) {
        val id = report.player
        val wasAnnounced = announcedShares.remove(id) != null
        when {
            report.won -> {
                gains[id] = report.amount.toString()
                payerIds.remove(id)
                blindOnly.remove(id)
                manualShares.remove(id)
            }
            report.amount > 0 -> {
                gains.remove(id)
                blindOnly.remove(id)
                if (id !in payerIds) payerIds.add(id)
                if (manual) manualShares[id] = report.amount.toString() else announcedShares[id] = report.amount
            }
            else -> { // paid nothing: a posted blind is still counted
                gains.remove(id)
                if (wasAnnounced) payerIds.remove(id)
            }
        }
    }

    LaunchedEffect(reports) {
        val activeIds = active.map { it.id }
        reports.values.filter { it.player in activeIds && appliedReports[it.player] != it }.forEach {
            appliedReports[it.player] = it
            errors = emptyList()
            apply(it)
        }
    }

    fun countBlinds() {
        if (blindsCountedFor == gains.keys.toSet()) return // coming back to this step: keep what was chosen
        blindsCountedFor = gains.keys.toSet()
        val losers = active.map { it.id }.filter { it !in gains }
        val posted = losers.filter { it in blinds && it !in payerIds }
        payerIds.addAll(posted)
        if (losers.size < 2) blindOnly.clear() // a single loser pays everything
        else if (!manual) blindOnly.addAll(posted)
        if (manual) posted.forEach { manualShares[it] = blinds.getValue(it).toString() }
    }

    fun next() {
        errors = when {
            gains.isEmpty() -> listOf(R.string.hand_error_no_winner)
            gains.values.any { it.toLongOrNull() == null } -> listOf(R.string.hand_error_gain_missing)
            else -> emptyList()
        }
        if (errors.isEmpty()) {
            countBlinds()
            payersStep = true
        }
    }

    fun validate() {
        val result = HandResult(gains.mapValues { it.value.toLong() }, orderedPayers.associateWith { amount(shareText(it)) })
        errors = onValidate(result).map { it.toMessageRes() }
    }

    fun backToWinners() {
        errors = emptyList()
        payersStep = false
    }
    BackHandler(enabled = payersStep, onBack = ::backToWinners)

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
                if (blindOnly.isNotEmpty()) {
                    Text(stringResource(R.string.hand_blinds_hint), Modifier.padding(bottom = 8.dp), color = InkSoft, fontSize = 14.sp)
                }
            } else {
                Text(
                    stringResource(R.string.hand_gain_hint), Modifier.padding(bottom = 8.dp), color = InkSoft, fontSize = 14.sp,
                )
            }
            active.forEach { player ->
                if (!payersStep) {
                    val isWinner = player.id in gains
                    PlayerRow(player, isWinner, enabled = true, reports[player.id]?.let { reportText(it) }) { toggleWinner(player.id) }
                    if (isWinner) {
                        AmountField(
                            stringResource(R.string.hand_gain_label, player.name), gains.getValue(player.id), "gain-${player.id}",
                            isError = errors.isNotEmpty() && amount(gains.getValue(player.id)) <= 0,
                        ) { errors = emptyList(); gains[player.id] = digitsOnly(it) }
                    }
                } else {
                    val isPayer = player.id in payerIds
                    val note = reports[player.id]?.let { reportText(it) }
                        ?: if (player.id in blindOnly) stringResource(R.string.hand_blind_only) else null
                    PlayerRow(player, isPayer, enabled = player.id !in gains, note) { togglePayer(player.id) }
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
                if (payersStep) LinkButton(R.string.hand_back, ::backToWinners)
                LinkButton(R.string.hand_skip) { confirmSkip = true }
            }
        }
    }

    if (confirmSkip) {
        AlertDialog(
            onDismissRequest = { confirmSkip = false },
            title = { Text(stringResource(R.string.hand_skip_title)) },
            text = { Text(stringResource(R.string.hand_skip_note)) },
            confirmButton = {
                TextButton({
                    confirmSkip = false
                    onSkip()
                }, colors = InkButton) { Text(stringResource(R.string.hand_skip_confirm)) }
            },
            dismissButton = { TextButton({ confirmSkip = false }, colors = InkButton) { Text(stringResource(R.string.hand_skip_dismiss)) } },
            containerColor = DialogContainer,
            titleContentColor = Ink,
            textContentColor = InkSoft,
        )
    }
}

/** "Announced: paid 100", shown next to a player's name. */
@Composable
internal fun reportText(report: HandReport): String = when {
    report.won -> stringResource(R.string.report_won, formatStack(report.amount))
    report.amount > 0 -> stringResource(R.string.report_paid, formatStack(report.amount))
    else -> stringResource(R.string.report_nothing)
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
private fun PlayerRow(player: Player, selected: Boolean, enabled: Boolean, note: String? = null, onToggle: () -> Unit) {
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
            Column(Modifier.weight(1f).then(dim).padding(horizontal = 10.dp)) {
                Text(
                    player.name,
                    color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (note != null) Text(note, color = InkSoft, fontSize = 13.sp)
            }
            Text(formatStack(player.stack), color = InkSoft, fontSize = 14.sp, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun AmountField(label: String, value: String, tag: String, isError: Boolean = false, onChange: (String) -> Unit) {
    GlassTextField(
        value, onChange, label, Modifier.fillMaxWidth().testTag(tag), KeyboardOptions(keyboardType = KeyboardType.Number), isError = isError,
    )
}
