package com.pokerassistant.ui.setup

import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.domain.BlindLevels
import com.pokerassistant.domain.ChipPlan
import com.pokerassistant.domain.Settings
import com.pokerassistant.ui.components.GlassTextField
import com.pokerassistant.ui.components.digitsOnly
import com.pokerassistant.ui.theme.GlassFill
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.InkSoft
import com.pokerassistant.ui.theme.OnInk

private const val DEFAULT_BIG_BLIND = 20L
private const val LEVEL_COUNT = 12
private const val DEFAULT_MINUTES = 15
private const val MAX_PLANNED_REBUYS = 1000 // more never fits a case anyway

/**
 * Editable text/boolean state behind [SettingsFields]. [from] fills it from existing settings; [toSettings] gives
 * them back, keeping [initial]'s levels while the starting big blind is unchanged (so custom levels survive).
 */
class SettingsFormState private constructor(private val initial: Settings) {
    var startingStack by mutableStateOf(initial.startingStack.toString())
    var chipTracking by mutableStateOf(initial.chipTrackingEnabled)
    var mode by mutableStateOf(BlindMode.of(initial))
    var handsPerLevel by mutableStateOf(initial.handsPerLevel.toString())
    /** Levels last [minutesPerLevel] instead of [handsPerLevel]. */
    var timed by mutableStateOf(initial.minutesPerLevel > 0)
    var minutesPerLevel by mutableStateOf((initial.minutesPerLevel.takeIf { it > 0 } ?: DEFAULT_MINUTES).toString())
    var rebuys by mutableStateOf(initial.rebuysEnabled)
    var rebuysPerPlayer by mutableStateOf(initial.rebuysPerPlayer.toString())
    var lastRebuyLevel by mutableStateOf(initial.lastRebuyLevel.toString())
    var increment by mutableStateOf((initial.fixedIncrement.takeIf { it > 0 } ?: initialBigBlind()).toString())
    var startBigBlind by mutableStateOf(initialBigBlind().toString())

    private fun initialBigBlind() = initial.levels.firstOrNull()?.bigBlind ?: DEFAULT_BIG_BLIND

    /** String resources of the fields that cannot be used; a field that is not shown is not checked. */
    fun errors(showStartingStack: Boolean): List<Int> = listOfNotNull(
        R.string.error_stack_not_positive.takeIf { showStartingStack && positive(startingStack) == null },
        R.string.error_hands_per_level_not_positive.takeIf { mode != BlindMode.OFF && !timed && positive(handsPerLevel) == null },
        R.string.error_minutes_per_level_not_positive.takeIf { mode != BlindMode.OFF && timed && positive(minutesPerLevel) == null },
        R.string.error_increment_not_positive.takeIf { mode == BlindMode.FIXED && positive(increment) == null },
        R.string.error_big_blind_not_positive.takeIf { positive(startBigBlind) == null },
        R.string.error_rebuys_not_positive.takeIf { rebuys && positive(rebuysPerPlayer) == null },
        R.string.error_last_rebuy_level_not_positive.takeIf { rebuys && mode != BlindMode.OFF && positive(lastRebuyLevel) == null },
    )

    /** Meant for a form whose [errors] is empty; an unusable field falls back to its initial value. */
    fun toSettings(): Settings {
        val bigBlind = positive(startBigBlind)
        return Settings(
            startingStack = positive(startingStack) ?: initial.startingStack,
            chipTrackingEnabled = chipTracking,
            escalationEnabled = mode != BlindMode.OFF,
            handsPerLevel = positiveInt(handsPerLevel) ?: initial.handsPerLevel,
            levels = when (bigBlind) {
                null, initialBigBlind() -> initial.levels.ifEmpty { BlindLevels.generate(DEFAULT_BIG_BLIND, LEVEL_COUNT) }
                else -> BlindLevels.generate(bigBlind, LEVEL_COUNT, initial.growth)
            },
            growth = initial.growth,
            fixedIncrement = if (mode == BlindMode.FIXED) positive(increment) ?: initial.fixedIncrement else 0,
            minutesPerLevel = if (timed) positiveInt(minutesPerLevel) ?: DEFAULT_MINUTES else 0,
            rebuysEnabled = rebuys,
            rebuysPerPlayer = positiveInt(rebuysPerPlayer) ?: initial.rebuysPerPlayer,
            lastRebuyLevel = positiveInt(lastRebuyLevel) ?: initial.lastRebuyLevel,
        )
    }

    /** Copies the stack and blinds of [plan]; the blinds then rise by a fixed amount, payable with the chips dealt. */
    fun use(plan: ChipPlan) {
        startingStack = plan.stack.toString()
        startBigBlind = plan.bigBlind.toString()
        mode = BlindMode.FIXED
        increment = plan.increment.toString()
    }

    /** Half stacks to keep in the case: everybody but the last player standing may use all their rebuys. */
    fun rebuysToPlan(players: Int): Int =
        if (rebuys) (players - 1) * (positiveInt(rebuysPerPlayer) ?: initial.rebuysPerPlayer).coerceAtMost(MAX_PLANNED_REBUYS) else 0

    private fun positiveInt(text: String) = positive(text)?.coerceAtMost(Int.MAX_VALUE.toLong())?.toInt()

    private fun positive(text: String) = text.toLongOrNull()?.takeIf { it > 0 }

    companion object {
        fun from(settings: Settings = Settings()) = SettingsFormState(settings)
    }
}

/** How the blinds rise: with the chips in play, by a fixed amount per level, or not at all. */
enum class BlindMode(@StringRes val label: Int) {
    AUTO(R.string.blind_mode_auto), FIXED(R.string.blind_mode_fixed), OFF(R.string.blind_mode_off);

    companion object {
        fun of(s: Settings) = when {
            !s.escalationEnabled -> OFF
            s.fixedIncrement > 0 -> FIXED
            else -> AUTO
        }
    }
}

/** Chip tracking switch, blind mode and rebuys, plus the starting stack when [showStartingStack] is set.
 * [refusals] = how many times the form was refused: each one scrolls to the first field to fix. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SettingsFields(state: SettingsFormState, showStartingStack: Boolean, modifier: Modifier = Modifier, refusals: Int = 0) {
    // Once refused, each unusable field shows its message until it is fixed.
    val errors = if (refusals > 0) state.errors(showStartingStack) else emptyList()

    @Composable
    fun NumberField(@StringRes label: Int, value: String, tag: String, @StringRes error: Int, onChange: (String) -> Unit) {
        val shown = error in errors
        val requester = remember { BringIntoViewRequester() }
        LaunchedEffect(refusals) { if (error == errors.firstOrNull()) requester.bringIntoView() }
        Box(Modifier.bringIntoViewRequester(requester)) {
            GlassTextField(
                value, onChange, stringResource(label), Modifier.fillMaxWidth().testTag(tag),
                KeyboardOptions(keyboardType = KeyboardType.Number), if (shown) stringResource(error) else null,
            )
        }
    }


    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showStartingStack) {
            NumberField(R.string.settings_starting_stack, state.startingStack, "starting-stack", R.string.error_stack_not_positive) {
                state.startingStack = digitsOnly(it)
            }
        }
        SwitchRow(R.string.settings_chip_tracking, state.chipTracking) { state.chipTracking = it }
        Segments(
            R.string.settings_escalation, BlindMode.values().toList(), state.mode, { it.label }, { "blind-mode-${it.name.lowercase()}" },
        ) { state.mode = it }
        if (state.mode != BlindMode.OFF) {
            Segments(
                R.string.settings_level_unit, listOf(false, true), state.timed,
                { if (it) R.string.settings_unit_minutes else R.string.settings_unit_hands },
                { if (it) "level-unit-minutes" else "level-unit-hands" },
            ) { state.timed = it }
        }
        if (state.mode != BlindMode.OFF && state.timed) {
            NumberField(R.string.settings_minutes_per_level, state.minutesPerLevel, "minutes-per-level", R.string.error_minutes_per_level_not_positive) {
                state.minutesPerLevel = digitsOnly(it)
            }
        }
        if (state.mode != BlindMode.OFF && !state.timed) {
            NumberField(R.string.settings_hands_per_level, state.handsPerLevel, "hands-per-level", R.string.error_hands_per_level_not_positive) {
                state.handsPerLevel = digitsOnly(it)
            }
        }
        if (state.mode == BlindMode.FIXED) {
            NumberField(R.string.settings_fixed_increment, state.increment, "fixed-increment", R.string.error_increment_not_positive) {
                state.increment = digitsOnly(it)
            }
        }
        NumberField(R.string.settings_start_big_blind, state.startBigBlind, "start-big-blind", R.string.error_big_blind_not_positive) {
            state.startBigBlind = digitsOnly(it)
        }
        SwitchRow(R.string.settings_rebuys, state.rebuys) { state.rebuys = it }
        if (state.rebuys) {
            Text(stringResource(R.string.settings_rebuys_hint), color = InkSoft, fontSize = 14.sp)
            if (showStartingStack) Text(stringResource(R.string.settings_rebuys_case_hint), color = InkSoft, fontSize = 14.sp)
            NumberField(R.string.settings_rebuys_per_player, state.rebuysPerPlayer, "rebuys-per-player", R.string.error_rebuys_not_positive) {
                state.rebuysPerPlayer = digitsOnly(it)
            }
            if (state.mode != BlindMode.OFF) {
                NumberField(R.string.settings_last_rebuy_level, state.lastRebuyLevel, "last-rebuy-level", R.string.error_last_rebuy_level_not_positive) {
                    state.lastRebuyLevel = digitsOnly(it)
                }
            }
        }
    }
}

/** Radio-style segments under a title; each is one accessibility node with its selected state. */
@Composable
private fun <T> Segments(
    @StringRes title: Int, options: List<T>, selected: T, label: (T) -> Int, tag: (T) -> String, onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(title), color = Ink, fontSize = 16.sp)
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                val on = option == selected
                Box(
                    Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (on) Ink else GlassFill)
                        .selectable(on, role = Role.RadioButton, onClick = { onSelect(option) })
                        .testTag(tag(option)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(label(option)), color = if (on) OnInk else Ink, fontSize = 16.sp)
                }
            }
        }
    }
}

/** The whole row is the switch: one accessibility node with the label and the checked state. */
@Composable
internal fun SwitchRow(@StringRes label: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(stringResource(label), color = Ink, fontSize = 16.sp)
        Switch(
            checked, onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnInk, checkedTrackColor = Ink, checkedBorderColor = Ink,
                uncheckedThumbColor = InkSoft, uncheckedTrackColor = GlassFill, uncheckedBorderColor = InkSoft,
            ),
        )
    }
}
