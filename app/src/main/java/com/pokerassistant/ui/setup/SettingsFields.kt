package com.pokerassistant.ui.setup

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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

/**
 * Editable text/boolean state behind [SettingsFields]. [from] fills it from existing settings; [toSettings] gives
 * them back, keeping [initial]'s levels while the starting big blind is unchanged (so custom levels survive).
 */
class SettingsFormState private constructor(private val initial: Settings) {
    var startingStack by mutableStateOf(initial.startingStack.toString())
    var chipTracking by mutableStateOf(initial.chipTrackingEnabled)
    var mode by mutableStateOf(BlindMode.of(initial))
    var handsPerLevel by mutableStateOf(initial.handsPerLevel.toString())
    var increment by mutableStateOf((initial.fixedIncrement.takeIf { it > 0 } ?: initialBigBlind()).toString())
    var startBigBlind by mutableStateOf(initialBigBlind().toString())

    private fun initialBigBlind() = initial.levels.firstOrNull()?.bigBlind ?: DEFAULT_BIG_BLIND

    /** String resources of the fields that cannot be used; "hands per level" is not checked while the mode is [BlindMode.OFF]. */
    fun errors(showStartingStack: Boolean): List<Int> = listOfNotNull(
        R.string.error_stack_not_positive.takeIf { showStartingStack && positive(startingStack) == null },
        R.string.error_hands_per_level_not_positive.takeIf { mode != BlindMode.OFF && positive(handsPerLevel) == null },
        R.string.error_increment_not_positive.takeIf { mode == BlindMode.FIXED && positive(increment) == null },
        R.string.error_big_blind_not_positive.takeIf { positive(startBigBlind) == null },
    )

    /** Meant for a form whose [errors] is empty; an unusable field falls back to its initial value. */
    fun toSettings(): Settings {
        val bigBlind = positive(startBigBlind)
        return Settings(
            startingStack = positive(startingStack) ?: initial.startingStack,
            chipTrackingEnabled = chipTracking,
            escalationEnabled = mode != BlindMode.OFF,
            handsPerLevel = positive(handsPerLevel)?.coerceAtMost(Int.MAX_VALUE.toLong())?.toInt() ?: initial.handsPerLevel,
            levels = when (bigBlind) {
                null, initialBigBlind() -> initial.levels.ifEmpty { BlindLevels.generate(DEFAULT_BIG_BLIND, LEVEL_COUNT) }
                else -> BlindLevels.generate(bigBlind, LEVEL_COUNT, initial.growth)
            },
            growth = initial.growth,
            fixedIncrement = if (mode == BlindMode.FIXED) positive(increment) ?: initial.fixedIncrement else 0,
        )
    }

    /** Copies the stack and blinds of [plan]; the blinds then rise by a fixed amount, payable with the chips dealt. */
    fun use(plan: ChipPlan) {
        startingStack = plan.stack.toString()
        startBigBlind = plan.bigBlind.toString()
        mode = BlindMode.FIXED
        increment = plan.increment.toString()
    }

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

/** Chip tracking switch and blind mode selector, plus the starting stack when [showStartingStack] is set. */
@Composable
fun SettingsFields(state: SettingsFormState, showStartingStack: Boolean, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showStartingStack) {
            NumberField(R.string.settings_starting_stack, state.startingStack, "starting-stack") {
                state.startingStack = digitsOnly(it)
            }
        }
        SwitchRow(R.string.settings_chip_tracking, state.chipTracking) { state.chipTracking = it }
        ModeSelector(state.mode) { state.mode = it }
        if (state.mode != BlindMode.OFF) {
            NumberField(R.string.settings_hands_per_level, state.handsPerLevel, "hands-per-level") {
                state.handsPerLevel = digitsOnly(it)
            }
        }
        if (state.mode == BlindMode.FIXED) {
            NumberField(R.string.settings_fixed_increment, state.increment, "fixed-increment") {
                state.increment = digitsOnly(it)
            }
        }
        NumberField(R.string.settings_start_big_blind, state.startBigBlind, "start-big-blind") {
            state.startBigBlind = digitsOnly(it)
        }
    }
}

@Composable
private fun NumberField(@StringRes label: Int, value: String, tag: String, onChange: (String) -> Unit) {
    GlassTextField(
        value, onChange, stringResource(label),
        Modifier.fillMaxWidth().testTag(tag),
        KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}

/** Three radio-style segments under the "blind escalation" title; each is one accessibility node with its selected state. */
@Composable
private fun ModeSelector(selected: BlindMode, onSelect: (BlindMode) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.settings_escalation), color = Ink, fontSize = 16.sp)
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BlindMode.values().forEach { mode ->
                val on = mode == selected
                Box(
                    Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (on) Ink else GlassFill)
                        .selectable(on, role = Role.RadioButton, onClick = { onSelect(mode) })
                        .testTag("blind-mode-${mode.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(mode.label), color = if (on) OnInk else Ink, fontSize = 16.sp)
                }
            }
        }
    }
}

/** The whole row is the switch: one accessibility node with the label and the checked state. */
@Composable
private fun SwitchRow(@StringRes label: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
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
