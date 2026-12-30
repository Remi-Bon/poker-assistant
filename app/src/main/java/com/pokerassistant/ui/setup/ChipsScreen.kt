package com.pokerassistant.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.domain.CHIP_VALUES
import com.pokerassistant.domain.ChipPlan
import com.pokerassistant.domain.chipPlan
import com.pokerassistant.ui.components.GlassButton
import com.pokerassistant.ui.components.GlassCard
import com.pokerassistant.ui.components.GlassTextField
import com.pokerassistant.ui.components.LabelOverhang
import com.pokerassistant.ui.components.PrimaryButton
import com.pokerassistant.ui.components.ScreenTitle
import com.pokerassistant.ui.components.digitsOnly
import com.pokerassistant.ui.components.fadingVerticalScroll
import com.pokerassistant.ui.components.formatStack
import com.pokerassistant.ui.manage.BackButton
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.InkSoft

private const val MAX_COUNT_DIGITS = 4
private const val MAX_VALUE_DIGITS = 6

/**
 * Buy-in calculator: from the chips in the case, what to deal to each of the [players] and which blinds to play.
 * [rebuys] = half stacks kept in the case for the players who come back, 0 while the [onRebuysChange] switch is off.
 * [onCaseChange] is called at every edit; [onUse] receives the plan to copy into the game settings.
 */
@Composable
fun ChipsScreen(
    initialCase: Map<Int, Int>, players: Int, onCaseChange: (Map<Int, Int>) -> Unit, onUse: (ChipPlan) -> Unit, onBack: () -> Unit,
    rebuys: Int = 0, onRebuysChange: (Boolean) -> Unit = {},
) {
    var case by remember { mutableStateOf(initialCase) }
    var values by remember { mutableStateOf((CHIP_VALUES + initialCase.keys).distinct().sorted()) }
    var newValue by remember { mutableStateOf("") }
    val plan = remember(case, players, rebuys) { chipPlan(case, players, rebuys) }

    // The gradient is drawn by the app root: no background here.
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Column(
            Modifier.weight(1f).fadingVerticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ScreenTitle(stringResource(R.string.chips_title), Modifier.padding(top = 26.dp))
            Text(stringResource(R.string.chips_hint), color = InkSoft, fontSize = 14.sp)
            values.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { value ->
                        GlassTextField(
                            case[value]?.toString().orEmpty(),
                            {
                                val count = digitsOnly(it).take(MAX_COUNT_DIGITS).toIntOrNull()
                                case = if (count == null) case - value else case + (value to count)
                                onCaseChange(case)
                            },
                            stringResource(R.string.chips_of_value, formatStack(value.toLong())),
                            Modifier.weight(1f).testTag("chips-$value"),
                            KeyboardOptions(keyboardType = KeyboardType.Number),
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassTextField(
                    newValue, { newValue = digitsOnly(it).take(MAX_VALUE_DIGITS) }, stringResource(R.string.chips_new_value),
                    Modifier.weight(1f).testTag("new-chip-value"), KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                val added = newValue.toIntOrNull()?.takeIf { it > 0 && it !in values }
                GlassButton(
                    stringResource(R.string.players_add_button),
                    {
                        if (added != null) {
                            values = (values + added).sorted()
                            newValue = ""
                        }
                    },
                    Modifier.padding(top = LabelOverhang), enabled = added != null,
                )
            }
            SwitchRow(R.string.settings_rebuys, rebuys > 0, onRebuysChange)
            GlassCard(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (plan == null) {
                        Text(stringResource(if (rebuys > 0) R.string.chips_not_enough_rebuys else R.string.chips_not_enough, players), color = InkSoft, fontSize = 14.sp)
                    } else {
                        PlanDetails(plan, players, rebuys)
                    }
                }
            }
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            PrimaryButton(
                stringResource(R.string.chips_use), { plan?.let(onUse) }, Modifier.fillMaxWidth().padding(top = 12.dp), enabled = plan != null,
            )
            BackButton(onBack)
        }
    }
}

@Composable
private fun PlanDetails(plan: ChipPlan, players: Int, rebuys: Int) {
    Text(stringResource(R.string.chips_per_player, players), color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    plan.chips.forEach { (value, count) ->
        Text(stringResource(R.string.chips_line, count, formatStack(value.toLong())), color = Ink, fontSize = 16.sp)
    }
    Text(
        stringResource(R.string.settings_screen_starting_stack, formatStack(plan.stack)),
        Modifier.padding(top = 8.dp), color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
    )
    Text(
        stringResource(R.string.chips_blinds, formatStack(plan.smallBlind), formatStack(plan.bigBlind), formatStack(plan.increment)),
        color = Ink, fontSize = 16.sp,
    )
    if (plan.rebuyChips.isNotEmpty()) {
        Text(
            stringResource(R.string.chips_rebuys, rebuys), Modifier.padding(top = 8.dp),
            color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
        )
        plan.rebuyChips.forEach { (value, count) ->
            Text(stringResource(R.string.chips_line, count, formatStack(value.toLong())), color = Ink, fontSize = 16.sp)
        }
    }
}
