package com.pokerassistant.ui.game

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.domain.GameSummary
import com.pokerassistant.domain.HandRecord
import com.pokerassistant.domain.Player
import com.pokerassistant.ui.components.ChipStack
import com.pokerassistant.ui.components.GlassCard
import com.pokerassistant.ui.components.PlayerAvatar
import com.pokerassistant.ui.components.PrimaryButton
import com.pokerassistant.ui.components.formatStack
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.InkSoft

/**
 * Shown instead of the game screen once a single player is left. [levelIndex] is the blind level the game ended on
 * (it sets the colour and height of the chip tower). A null action is not shown.
 * [summary] adds the ranking and, when every hand has its result, the statistics.
 */
@Composable
fun GameOverScreen(
    winner: Player, onUndo: (() -> Unit)?, onNewGame: (() -> Unit)?, onOpenPlayers: (() -> Unit)? = null, levelIndex: Int = 0,
    summary: GameSummary? = null,
) {
    // The gradient is drawn by the app root: no background here.
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Column(
                    Modifier.semantics(mergeDescendants = true) {},
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        stringResource(R.string.game_over_eyebrow),
                        color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.14.em,
                    )
                    Text(
                        winner.name,
                        modifier = Modifier.padding(top = 6.dp),
                        color = Ink, fontSize = 48.sp, fontWeight = FontWeight.ExtraLight, letterSpacing = (-0.02).em,
                        textAlign = TextAlign.Center,
                    )
                    // The initial is decoration: the merged node already reads the winner's name.
                    PlayerAvatar(winner, 96.dp, Modifier.padding(top = 20.dp).clearAndSetSemantics {})
                    ChipStack(levelIndex, Modifier.padding(top = 14.dp).width(120.dp), trimTop = true)
                }
                if (summary != null) SummaryCard(summary)
            }
        }
        if (onNewGame != null) PrimaryButton(stringResource(R.string.new_game), onNewGame, Modifier.fillMaxWidth())
        Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 22.dp)) {
            if (onUndo != null) SecondaryAction(R.string.game_over_undo, onUndo)
            if (onOpenPlayers != null) SecondaryAction(R.string.game_action_players, onOpenPlayers) // a rebuy or a reinstated player reopens the game
        }
    }
}

@Composable
private fun SummaryCard(summary: GameSummary) {
    GlassCard(Modifier.fillMaxWidth().padding(top = 20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                pluralStringResource(R.plurals.summary_title, summary.hands, summary.hands),
                color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
            )
            summary.ranking.forEachIndexed { i, player ->
                val details = listOfNotNull(
                    player.handsWon?.let { pluralStringResource(R.plurals.summary_hands_won, it, it) },
                    player.rebuys.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.summary_rebuys, it, it) },
                )
                Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.summary_rank, i + 1, player.name), Modifier.weight(1f), color = Ink, fontSize = 16.sp)
                    Text(details.joinToString(" · "), Modifier.padding(start = 8.dp), color = InkSoft, fontSize = 13.sp)
                }
            }
            summary.biggestWin?.let { RecordLine(R.string.summary_biggest_win, it) }
            summary.biggestLoss?.let { RecordLine(R.string.summary_biggest_loss, it) }
            if (summary.missingResults > 0) {
                Text(
                    pluralStringResource(R.plurals.summary_missing, summary.missingResults, summary.missingResults),
                    Modifier.padding(top = 6.dp), color = InkSoft, fontSize = 13.sp,
                )
            }
        }
    }
}

@Composable
private fun RecordLine(@StringRes label: Int, record: HandRecord) {
    Text(stringResource(label, record.name, formatStack(record.amount), record.hand), Modifier.padding(top = 6.dp), color = Ink, fontSize = 14.sp)
}

@Composable
private fun SecondaryAction(@StringRes label: Int, onClick: () -> Unit) {
    TextButton(
        onClick, Modifier.fillMaxWidth().heightIn(min = 48.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = InkSoft),
    ) { Text(stringResource(label), fontSize = 15.sp, fontWeight = FontWeight.Medium) }
}
