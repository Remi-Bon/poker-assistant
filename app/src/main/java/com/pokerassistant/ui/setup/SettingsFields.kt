package com.pokerassistant.ui.setup

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.domain.BlindLevels
import com.pokerassistant.domain.Settings
import com.pokerassistant.ui.theme.GlassBorder
import com.pokerassistant.ui.theme.GlassFill
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.InkSoft
import com.pokerassistant.ui.theme.OnInk

private const val MAX_DIGITS = 12
private const val DEFAULT_BIG_BLIND = 20L
private const val LEVEL_COUNT = 12

internal fun digitsOnly(text: String) = text.filter { it in '0'..'9' }.take(MAX_DIGITS)

/**
 * Editable text/boolean state behind [SettingsFields]. [from] fills it from existing settings; [toSettings] gives
 * them back, keeping [initial]'s levels while the starting big blind is unchanged (so custom levels survive).
 */
class SettingsFormState private constructor(private val initial: Settings) {
    var startingStack by mutableStateOf(initial.startingStack.toString())
    var chipTracking by mutableStateOf(initial.chipTrackingEnabled)
    var escalation by mutableStateOf(initial.escalationEnabled)
    var handsPerLevel by mutableStateOf(initial.handsPerLevel.toString())
    var startBigBlind by mutableStateOf(initialBigBlind().toString())

    private fun initialBigBlind() = initial.levels.firstOrNull()?.bigBlind ?: DEFAULT_BIG_BLIND

    /** String resources of the fields that cannot be used; "hands per level" is not checked while escalation is off. */
    fun errors(showStartingStack: Boolean): List<Int> = listOfNotNull(
        R.string.error_stack_not_positive.takeIf { showStartingStack && positive(startingStack) == null },
        R.string.error_hands_per_level_not_positive.takeIf { escalation && positive(handsPerLevel) == null },
        R.string.error_big_blind_not_positive.takeIf { positive(startBigBlind) == null },
    )

    /** Meant for a form whose [errors] is empty; an unusable field falls back to its initial value. */
    fun toSettings(): Settings {
        val bigBlind = positive(startBigBlind)
        return Settings(
            startingStack = positive(startingStack) ?: initial.startingStack,
            chipTrackingEnabled = chipTracking,
            escalationEnabled = escalation,
            handsPerLevel = positive(handsPerLevel)?.coerceAtMost(Int.MAX_VALUE.toLong())?.toInt() ?: initial.handsPerLevel,
            levels = when (bigBlind) {
                null, initialBigBlind() -> initial.levels.ifEmpty { BlindLevels.generate(DEFAULT_BIG_BLIND, LEVEL_COUNT) }
                else -> BlindLevels.generate(bigBlind, LEVEL_COUNT)
            },
        )
    }

    private fun positive(text: String) = text.toLongOrNull()?.takeIf { it > 0 }

    companion object {
        fun from(settings: Settings = Settings()) = SettingsFormState(settings)
    }
}

/** Chip tracking and blind escalation switches, plus the starting stack when [showStartingStack] is set. */
@Composable
fun SettingsFields(state: SettingsFormState, showStartingStack: Boolean, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showStartingStack) {
            NumberField(R.string.settings_starting_stack, state.startingStack, "starting-stack") {
                state.startingStack = digitsOnly(it)
            }
        }
        SwitchRow(R.string.settings_chip_tracking, state.chipTracking) { state.chipTracking = it }
        SwitchRow(R.string.settings_escalation, state.escalation) { state.escalation = it }
        if (state.escalation) {
            NumberField(R.string.settings_hands_per_level, state.handsPerLevel, "hands-per-level") {
                state.handsPerLevel = digitsOnly(it)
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

private val FieldShape = RoundedCornerShape(14.dp)

// Material draws a floating label over the top border (the overhang above the container).
private val LabelOverhang = 8.dp

/**
 * Single-line outlined text field on glass. The glass fill is painted on the whole field box rather than by the
 * Material container: Material cuts a rectangle out of its container around the floating label, which would
 * show the raw gradient as a darker patch behind the label.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GlassTextField(
    value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val colors = fieldColors()
    BasicTextField(
        value, onValueChange,
        modifier = modifier.padding(top = LabelOverhang).semantics(mergeDescendants = true) {}
            .background(GlassFill, FieldShape).defaultMinSize(minWidth = OutlinedTextFieldDefaults.MinWidth, minHeight = OutlinedTextFieldDefaults.MinHeight),
        textStyle = LocalTextStyle.current.merge(TextStyle(color = Ink)),
        keyboardOptions = keyboardOptions,
        singleLine = true,
        cursorBrush = SolidColor(Ink),
        interactionSource = interactionSource,
        decorationBox = { innerTextField ->
            OutlinedTextFieldDefaults.DecorationBox(
                value = value, innerTextField = innerTextField, enabled = true, singleLine = true,
                visualTransformation = VisualTransformation.None, interactionSource = interactionSource,
                label = { Text(label) }, colors = colors,
                container = { OutlinedTextFieldDefaults.Container(true, false, interactionSource, colors = colors, shape = FieldShape) },
            )
        },
    )
}

/** Glass text-field colours: `Ink` text and cursor, `Ink` border only while focused, `InkSoft` label; no container fill. */
@Composable
internal fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Ink, unfocusedTextColor = Ink, cursorColor = Ink,
    focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
    focusedBorderColor = Ink, unfocusedBorderColor = GlassBorder,
    focusedLabelColor = InkSoft, unfocusedLabelColor = InkSoft,
)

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
