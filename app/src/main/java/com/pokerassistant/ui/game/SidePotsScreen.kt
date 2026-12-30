package com.pokerassistant.ui.game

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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.domain.Bet
import com.pokerassistant.domain.Player
import com.pokerassistant.domain.splitPots
import com.pokerassistant.ui.components.GlassCard
import com.pokerassistant.ui.components.GlassTextField
import com.pokerassistant.ui.components.LabelOverhang
import com.pokerassistant.ui.components.ScreenTitle
import com.pokerassistant.ui.components.digitsOnly
import com.pokerassistant.ui.components.fadingVerticalScroll
import com.pokerassistant.ui.components.formatStack
import com.pokerassistant.ui.manage.BackButton
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.InkSoft
import com.pokerassistant.ui.theme.OnInk

/** Side-pot calculator, for the host and the guests alike. It changes nothing in the game. */
@Composable
fun SidePotsScreen(players: List<Player>, onBack: () -> Unit) {
    val amounts = remember { mutableStateMapOf<Long, String>() }
    val folded = remember { mutableStateMapOf<Long, Boolean>() }
    val names = players.associate { it.id to it.name }
    val split = splitPots(players.map { Bet(it.id, amounts[it.id]?.toLongOrNull() ?: 0, folded[it.id] == true) })

    // The gradient is drawn by the app root: no background here.
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Column(
            Modifier.weight(1f).fadingVerticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ScreenTitle(stringResource(R.string.pots_title), Modifier.padding(top = 26.dp))
            Text(stringResource(R.string.pots_hint), color = InkSoft, fontSize = 14.sp)
            players.forEach { player ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassTextField(
                        amounts[player.id].orEmpty(), { amounts[player.id] = digitsOnly(it) }, player.name,
                        Modifier.weight(1f).testTag("bet-${player.id}"), KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    val out = folded[player.id] == true
                    val description = stringResource(R.string.pots_folded_description, player.name)
                    Row(
                        Modifier.padding(start = 8.dp, top = LabelOverhang).heightIn(min = 48.dp).testTag("folded-${player.id}")
                            .toggleable(out, role = Role.Checkbox) { folded[player.id] = it }
                            .semantics { contentDescription = description },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            out, onCheckedChange = null, Modifier.padding(end = 6.dp),
                            colors = CheckboxDefaults.colors(checkedColor = Ink, uncheckedColor = Ink, checkmarkColor = OnInk),
                        )
                        Text(stringResource(R.string.pots_folded), Modifier.clearAndSetSemantics {}, color = Ink, fontSize = 14.sp)
                    }
                }
            }
            GlassCard(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (split.pots.isEmpty()) Text(stringResource(R.string.pots_empty), color = InkSoft, fontSize = 14.sp)
                    split.pots.forEachIndexed { i, pot ->
                        Column {
                            val label = if (i == 0) stringResource(R.string.pots_main) else stringResource(R.string.pots_side, i)
                            Text(
                                stringResource(R.string.pots_line, label, formatStack(pot.amount)),
                                color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                stringResource(R.string.pots_between, pot.playerIds.joinToString(", ") { names.getValue(it) }),
                                color = InkSoft, fontSize = 14.sp,
                            )
                        }
                    }
                    split.refundTo?.let {
                        Text(stringResource(R.string.pots_refund, names.getValue(it), formatStack(split.refund)), color = Ink, fontSize = 14.sp)
                    }
                }
            }
        }
        Column(Modifier.padding(horizontal = 20.dp)) { BackButton(onBack) }
    }
}
