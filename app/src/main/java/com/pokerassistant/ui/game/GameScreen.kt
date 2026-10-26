package com.pokerassistant.ui.game

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.domain.BlindLevel
import com.pokerassistant.domain.Game
import com.pokerassistant.domain.handsUntilNextLevel
import com.pokerassistant.domain.levelAt
import com.pokerassistant.domain.levelIndexAt
import com.pokerassistant.domain.nextLevelAt
import com.pokerassistant.ui.components.ChipStack
import com.pokerassistant.ui.components.fadingVerticalScroll
import com.pokerassistant.ui.components.GlassCard
import com.pokerassistant.ui.components.formatStack
import com.pokerassistant.ui.theme.GlassFill
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.InkSoft
import com.pokerassistant.ui.theme.OnInk

/** The screen everyone at the table looks at. [onUndo] is null when there is nothing to undo. */
@Composable
fun GameScreen(
    game: Game,
    canAdvance: Boolean,
    onNextHand: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenPlayers: () -> Unit,
    onOpenSettings: () -> Unit,
    onUndo: (() -> Unit)?,
) {
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Column(
            Modifier.weight(1f).fadingVerticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            BlindsHeader(game)
            NextLevelCard(game)
            Spacer(Modifier.height(14.dp))
            RoleCards(game)
            Text(
                stringResource(R.string.game_order_title), Modifier.padding(top = 14.dp, bottom = 8.dp),
                color = InkSoft, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.14.em,
            )
            OrderStrip(game)
        }
        NextHandButton(canAdvance, onNextHand)
        ActionBar(onOpenRules, onOpenPlayers, onOpenSettings, onUndo)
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
                color = InkSoft, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.16.em,
            )
            BigBlinds(blinds, Modifier.padding(top = 18.dp))
            Text(
                stringResource(R.string.game_blinds_label), Modifier.padding(top = 6.dp),
                color = InkSoft, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.16.em,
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

private fun blindValues(level: BlindLevel) = arrayOf(formatStack(level.smallBlind), formatStack(level.bigBlind))

@Composable
private fun NextLevelCard(game: Game) {
    val settings = game.settings
    val hand = game.handNumber
    val handsLeft = settings.handsUntilNextLevel(hand) ?: return
    val next = settings.nextLevelAt(hand) ?: return
    val hands = pluralStringResource(R.plurals.game_hands, handsLeft, handsLeft)
    val line = stringResource(R.string.game_next_level, hands, stringResource(R.string.game_blinds, *blindValues(next)))
    GlassCard(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(bold(line, hands), color = Ink, fontSize = 13.sp)
            val bar = RoundedCornerShape(2.dp)
            Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(4.dp).clip(bar).background(Ink.copy(alpha = 0.14f))) {
                val done = (settings.handsPerLevel - handsLeft).toFloat() / settings.handsPerLevel
                Box(Modifier.fillMaxWidth(done).fillMaxHeight().background(Ink.copy(alpha = 0.75f), bar))
            }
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

@Composable
private fun ActionBar(onOpenRules: () -> Unit, onOpenPlayers: () -> Unit, onOpenSettings: () -> Unit, onUndo: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onUndo != null) BarAction(R.string.game_action_undo, onUndo)
        BarAction(R.string.game_action_rules, onOpenRules)
        BarAction(R.string.game_action_players, onOpenPlayers)
        BarAction(R.string.game_action_settings, onOpenSettings)
    }
}

@Composable
private fun BarAction(@StringRes label: Int, onClick: () -> Unit) {
    TextButton(onClick, colors = ButtonDefaults.textButtonColors(contentColor = InkSoft)) {
        Text(stringResource(label), fontSize = 14.sp)
    }
}
