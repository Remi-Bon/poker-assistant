package com.pokerassistant.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import com.pokerassistant.ui.components.GlassCard
import com.pokerassistant.ui.components.GlassTextField
import com.pokerassistant.ui.components.PrimaryButton
import com.pokerassistant.ui.components.ScreenTitle
import com.pokerassistant.ui.components.digitsOnly
import com.pokerassistant.ui.components.fadingVerticalScroll
import com.pokerassistant.ui.components.formatStack
import com.pokerassistant.ui.manage.BackButton
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.InkSoft

private const val MAX_COUNT_DIGITS = 4

/**
 * Buy-in calculator: from the chips in the case, what to deal to each of the [players] and which blinds to play.
 * [onCaseChange] is called at every edit; [onUse] receives the plan to copy into the game settings.
 */
@Composable
fun ChipsScreen(
    initialCase: Map<Int, Int>, players: Int, onCaseChange: (Map<Int, Int>) -> Unit, onUse: (ChipPlan) -> Unit, onBack: () -> Unit,
) {
    var case by remember { mutableStateOf(initialCase) }
    val plan = remember(case, players) { chipPlan(case, players) }

    // The gradient is drawn by the app root: no background here.
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Column(
            Modifier.weight(1f).fadingVerticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ScreenTitle(stringResource(R.string.chips_title), Modifier.padding(top = 26.dp))
            Text(stringResource(R.string.chips_hint), color = InkSoft, fontSize = 14.sp)
            CHIP_VALUES.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { value ->
                        val count = case[value] ?: 0
                        GlassTextField(
                            if (count == 0) "" else count.toString(),
                            {
                                case = case + (value to (digitsOnly(it).take(MAX_COUNT_DIGITS).toIntOrNull() ?: 0))
                                onCaseChange(case)
                            },
                            stringResource(R.string.chips_of_value, formatStack(value.toLong())),
                            Modifier.weight(1f).testTag("chips-$value"),
                            KeyboardOptions(keyboardType = KeyboardType.Number),
                        )
                    }
                }
            }
            GlassCard(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (plan == null) {
                        Text(stringResource(R.string.chips_not_enough, players), color = InkSoft, fontSize = 14.sp)
                    } else {
                        PlanDetails(plan, players)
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
private fun PlanDetails(plan: ChipPlan, players: Int) {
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
}
