package com.pokerassistant.ui.game

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.domain.BlindLevel
import com.pokerassistant.domain.Game
import com.pokerassistant.domain.firstToAct
import com.pokerassistant.domain.handsBeforeRebuy
import com.pokerassistant.domain.handsUntilNextLevel
import com.pokerassistant.domain.levelAt
import com.pokerassistant.domain.levelIndexAt
import com.pokerassistant.domain.msUntilNextLevel
import com.pokerassistant.domain.nextLevelAt
import com.pokerassistant.domain.timed
import com.pokerassistant.ui.components.ChipStack
import com.pokerassistant.ui.components.fadingVerticalScroll
import com.pokerassistant.ui.components.GlassButton
import com.pokerassistant.ui.components.GlassCard
import com.pokerassistant.ui.components.formatStack
import com.pokerassistant.ui.theme.GlassFill
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.InkSoft
import com.pokerassistant.ui.theme.OnInk
import kotlinx.coroutines.delay

/**
 * The screen everyone at the table looks at. A null action is not shown (nothing to undo, or a guest who only watches).
 * [onPause] stops or restarts the clock of timed levels; [onRebuy] receives the player who comes back.
 * [shareCode] is the code guests type, null while the game is not shared; [reportCount] = players who announced their result.
 */
@Composable
fun GameScreen(
    game: Game,
    canAdvance: Boolean,
    onNextHand: (() -> Unit)?,
    onOpenRules: () -> Unit,
    onOpenPlayers: (() -> Unit)?,
    onOpenSettings: (() -> Unit)?,
    onUndo: (() -> Unit)?,
    onShare: (() -> Unit)? = null,
    shareCode: String? = null,
    reportCount: Int = 0,
    onOpenPots: (() -> Unit)? = null,
    onPause: (() -> Unit)? = null,
    onRebuy: ((Long) -> Unit)? = null,
) {
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Column(
            Modifier.weight(1f).fadingVerticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            BlindsHeader(game)
            MinBets(game)
            NextLevelCard(game, onPause)
            if (onRebuy != null) RebuyButtons(game, onRebuy)
            Spacer(Modifier.height(14.dp))
            RoleCards(game)
            FirstToActLine(game)
            Text(
                stringResource(R.string.game_order_title), Modifier.padding(top = 14.dp, bottom = 8.dp),
                color = InkSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.em,
            )
            OrderStrip(game)
            if (onShare != null) {
                val label = when {
                    shareCode == null -> stringResource(R.string.game_share)
                    reportCount == 0 -> stringResource(R.string.game_shared, shareCode)
                    else -> stringResource(R.string.game_shared_reports, shareCode, reportCount)
                }
                GlassButton(label, onShare, Modifier.fillMaxWidth().padding(top = 14.dp))
            }
        }
        if (onNextHand != null) NextHandButton(canAdvance, onNextHand)
        ActionBar(onOpenRules, onOpenPots, onOpenPlayers, onOpenSettings, onUndo)
    }
}

/** Big-blinds size by text length, so "100 000 / 200 000" still fits on one line beside the chips. */
fun bigBlindFontSize(text: String): TextUnit = when {
    text.length <= 8 -> 44.sp
    text.length <= 11 -> 36.sp
    text.length <= 14 -> 30.sp
    else -> 26.sp
}

@Composable
private fun BlindsHeader(game: Game) {
    val settings = game.settings
    val hand = game.handNumber
    val levelIndex = settings.levelIndexAt(hand)
    val blinds = stringResource(R.string.game_blinds, *blindValues(settings.levelAt(hand)))
    val towerWidth = if (blinds.length > 11) 64.dp else 92.dp
    Row(Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f).padding(start = 4.dp, top = 6.dp)) {
            Text(
                stringResource(R.string.game_header, hand, levelIndex + 1),
                color = InkSoft, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.em,
            )
            BigBlinds(blinds, Modifier.padding(top = 18.dp))
            Text(
                stringResource(R.string.game_blinds_label), Modifier.padding(top = 6.dp),
                color = InkSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.em,
            )
        }
        ChipStack(levelIndex, Modifier.padding(start = 8.dp).width(towerWidth))
    }
}

/** One line at [bigBlindFontSize], stepped down 2 sp at a time while a large font scale or a narrow column would clip it. */
@Composable
private fun BigBlinds(text: String, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val base = LocalTextStyle.current.merge(
            TextStyle(color = Ink, fontWeight = FontWeight.ExtraLight, letterSpacing = (-0.02).em),
        )
        var size = bigBlindFontSize(text).value
        while (size > MinBigBlindSp && measurer.measure(text, base.copy(fontSize = size.sp), softWrap = false, maxLines = 1)
                .size.width > constraints.maxWidth
        ) size -= 2f
        Text(text, style = base.copy(fontSize = size.sp), maxLines = 1, softWrap = false)
    }
}

private const val MinBigBlindSp = 14f

@Composable
private fun FirstToActLine(game: Game) {
    val first = game.firstToAct() ?: return
    Text(
        stringResource(R.string.game_first_to_act, first.preFlop.name, first.postFlop.name),
        Modifier.padding(start = 4.dp, top = 12.dp), color = Ink, fontSize = 14.sp,
    )
}

/** Smallest opening bet (the big blind) and smallest total for the first pre-flop raise (twice the big blind). */
@Composable
private fun MinBets(game: Game) {
    val bigBlind = game.settings.levelAt(game.handNumber).bigBlind
    Text(
        stringResource(R.string.game_min_bets, formatStack(bigBlind), formatStack(bigBlind * 2)),
        Modifier.padding(start = 4.dp, top = 8.dp, bottom = 6.dp), color = Ink, fontSize = 14.sp,
    )
}

private fun blindValues(level: BlindLevel) = arrayOf(formatStack(level.smallBlind), formatStack(level.bigBlind))

/** One button per eliminated player who may come back now. */
@Composable
private fun RebuyButtons(game: Game, onRebuy: (Long) -> Unit) {
    game.players.filter { game.handsBeforeRebuy(it) == 0 }.forEach { player ->
        GlassButton(
            stringResource(R.string.players_rebuy_description, player.name), { onRebuy(player.id) },
            Modifier.fillMaxWidth().padding(top = 8.dp),
        )
    }
}

/** Time left before the blinds rise, refreshed every second. */
@Composable
private fun TimedLevelCard(game: Game, next: BlindLevel, onPause: (() -> Unit)?) {
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(1000)
        }
    }
    val left = game.msUntilNextLevel(now) ?: return
    val paused = game.pausedAt > 0
    val seconds = (left + 999) / 1000
    val time = "%d:%02d".format(seconds / 60, seconds % 60)
    val blinds = stringResource(R.string.game_blinds, *blindValues(next))
    GlassCard(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Column(Modifier.padding(start = 14.dp, end = 14.dp, top = if (onPause == null) 10.dp else 0.dp, bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val line = when {
                    paused -> stringResource(R.string.game_paused, time)
                    left == 0L -> stringResource(R.string.game_level_due, blinds)
                    else -> stringResource(R.string.game_next_level, time, blinds)
                }
                Text(bold(line, time), Modifier.weight(1f), color = Ink, fontSize = 14.sp)
                if (onPause != null) BarAction(if (paused) R.string.game_resume else R.string.game_pause, onPause)
            }
            LevelBar(1 - left / (game.settings.minutesPerLevel * 60_000f), if (onPause == null) 8.dp else 0.dp)
        }
    }
}

@Composable
private fun LevelBar(done: Float, top: Dp = 8.dp) {
    val bar = RoundedCornerShape(2.dp)
    Box(Modifier.padding(top = top).fillMaxWidth().height(4.dp).clip(bar).background(Ink.copy(alpha = 0.14f))) {
        Box(Modifier.fillMaxWidth(done).fillMaxHeight().background(Ink.copy(alpha = 0.75f), bar))
    }
}

@Composable
private fun NextLevelCard(game: Game, onPause: (() -> Unit)?) {
    val settings = game.settings
    if (settings.timed) {
        settings.nextLevelAt(game.handNumber)?.let { TimedLevelCard(game, it, onPause) }
        return
    }
    val hand = game.handNumber
    val handsLeft = settings.handsUntilNextLevel(hand) ?: return
    val next = settings.nextLevelAt(hand) ?: return
    val hands = pluralStringResource(R.plurals.game_hands, handsLeft, handsLeft)
    val line = stringResource(R.string.game_next_level, hands, stringResource(R.string.game_blinds, *blindValues(next)))
    GlassCard(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(bold(line, hands), color = Ink, fontSize = 14.sp)
            LevelBar((settings.handsPerLevel - handsLeft).toFloat() / settings.handsPerLevel)
        }
    }
}

private fun bold(line: String, part: String): AnnotatedString = buildAnnotatedString {
    append(line)
    val start = line.indexOf(part)
    if (start >= 0) addStyle(SpanStyle(fontWeight = FontWeight.SemiBold), start, start + part.length)
}

@Composable
private fun NextHandButton(canAdvance: Boolean, onNextHand: () -> Unit) {
    Button(
        onClick = onNextHand,
        enabled = canAdvance,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp).height(54.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Ink, contentColor = OnInk,
            disabledContainerColor = GlassFill, disabledContentColor = Ink.copy(alpha = 0.5f),
        ),
    ) {
        Text(stringResource(R.string.game_next_hand), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActionBar(
    onOpenRules: () -> Unit, onOpenPots: (() -> Unit)?, onOpenPlayers: (() -> Unit)?, onOpenSettings: (() -> Unit)?, onUndo: (() -> Unit)?,
) {
    // Wraps on a second line when a large font leaves no room.
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceAround,
    ) {
        if (onUndo != null) BarAction(R.string.game_action_undo, onUndo)
        BarAction(R.string.game_action_rules, onOpenRules)
        if (onOpenPots != null) BarAction(R.string.game_action_pots, onOpenPots)
        if (onOpenPlayers != null) BarAction(R.string.game_action_players, onOpenPlayers)
        if (onOpenSettings != null) BarAction(R.string.game_action_settings, onOpenSettings)
    }
}

@Composable
private fun BarAction(@StringRes label: Int, onClick: () -> Unit) {
    TextButton(
        onClick, Modifier.heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 8.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = InkSoft),
    ) {
        Text(stringResource(label), fontSize = 14.sp)
    }
}
