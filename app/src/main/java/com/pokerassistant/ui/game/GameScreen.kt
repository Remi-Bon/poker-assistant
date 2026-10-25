package com.pokerassistant.ui.game

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.domain.BlindLevel
import com.pokerassistant.domain.Game
import com.pokerassistant.domain.Roles
import com.pokerassistant.domain.handsUntilNextLevel
import com.pokerassistant.domain.levelAt
import com.pokerassistant.domain.levelIndexAt
import com.pokerassistant.domain.nextLevelAt
import com.pokerassistant.ui.components.PlayerSeat
import com.pokerassistant.ui.components.Role
import com.pokerassistant.ui.components.TableFelt
import com.pokerassistant.ui.components.formatStack
import com.pokerassistant.ui.components.seatPositions
import com.pokerassistant.ui.theme.Background
import com.pokerassistant.ui.theme.BigBlindColor
import com.pokerassistant.ui.theme.DealerColor
import com.pokerassistant.ui.theme.SmallBlindColor
import com.pokerassistant.ui.theme.SurfaceBorder
import com.pokerassistant.ui.theme.SurfaceColor
import com.pokerassistant.ui.theme.TextFaint
import com.pokerassistant.ui.theme.TextMuted
import com.pokerassistant.ui.theme.TextPrimary
import com.pokerassistant.ui.theme.TextSecondary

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
    Column(Modifier.fillMaxSize().background(Background).safeDrawingPadding()) {
        ActionBar(onOpenRules, onOpenPlayers, onOpenSettings, onUndo)
        Header(game)
        Table(game, Modifier.weight(1f).fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 20.dp))
        Legend()
        NextHandButton(canAdvance, onNextHand)
    }
}

@Composable
private fun ActionBar(onOpenRules: () -> Unit, onOpenPlayers: () -> Unit, onOpenSettings: () -> Unit, onUndo: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onUndo != null) BarAction(R.string.game_action_undo, onUndo)
        Spacer(Modifier.weight(1f))
        BarAction(R.string.game_action_rules, onOpenRules)
        BarAction(R.string.game_action_players, onOpenPlayers)
        BarAction(R.string.game_action_settings, onOpenSettings)
    }
}

@Composable
private fun BarAction(@StringRes label: Int, onClick: () -> Unit) {
    TextButton(onClick, colors = ButtonDefaults.textButtonColors(contentColor = TextMuted)) {
        Text(stringResource(label), fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun Header(game: Game) {
    val settings = game.settings
    val hand = game.handNumber
    Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            stringResource(R.string.game_header, hand, settings.levelIndexAt(hand) + 1),
            color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.14.em,
        )
        Text(
            bigBlinds(stringResource(R.string.game_blinds, *blindValues(settings.levelAt(hand)))),
            modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
            color = TextPrimary, fontSize = 44.sp, fontWeight = FontWeight.Bold,
            letterSpacing = (-0.02).em,
        )
        val handsLeft = settings.handsUntilNextLevel(hand)
        val next = settings.nextLevelAt(hand)
        if (handsLeft != null && next != null) {
            val hands = pluralStringResource(R.plurals.game_hands, handsLeft, handsLeft)
            val line = stringResource(R.string.game_next_level, hands, stringResource(R.string.game_blinds, *blindValues(next)))
            val pill = RoundedCornerShape(20.dp)
            Text(
                highlight(line, hands),
                modifier = Modifier.background(SurfaceColor, pill).border(1.dp, SurfaceBorder, pill)
                    .padding(horizontal = 13.dp, vertical = 6.dp),
                color = TextSecondary, fontSize = 12.sp,
            )
        }
    }
}

private fun blindValues(level: BlindLevel) = arrayOf(formatStack(level.smallBlind), formatStack(level.bigBlind))

/** Muted slash with narrow spaces, as in the mockup ("50 / 100" stays the accessible text). */
private fun bigBlinds(text: String): AnnotatedString = buildAnnotatedString {
    append(text)
    val slash = text.indexOf('/')
    if (slash > 0) {
        addStyle(SpanStyle(color = TextFaint, fontWeight = FontWeight.Medium), slash, slash + 1)
        addStyle(SpanStyle(fontSize = 16.sp), slash - 1, slash)
        addStyle(SpanStyle(fontSize = 16.sp), slash + 1, minOf(slash + 2, text.length))
    }
}

private fun highlight(line: String, part: String): AnnotatedString = buildAnnotatedString {
    append(line)
    val start = line.indexOf(part)
    if (start >= 0) addStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.SemiBold), start, start + part.length)
}

// Mockup proportions: a 300 x 370 table, the felt inset by 44 x 50, seat centres on a 125 x 158 ellipse.
private const val TABLE_RATIO = 300f / 370f
private const val FELT_INSET_X = 44f / 300f
private const val FELT_INSET_Y = 50f / 370f
private const val SEAT_RADIUS_X = 125f / 300f
private const val SEAT_RADIUS_Y = 158f / 370f
private val SeatHalfWidth = 38.dp

@Composable
private fun Table(game: Game, modifier: Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val width = min(maxWidth, maxHeight * TABLE_RATIO)
        val height = width / TABLE_RATIO
        Box(Modifier.size(width, height)) {
            Box(
                Modifier.matchParentSize().padding(horizontal = width * FELT_INSET_X, vertical = height * FELT_INSET_Y),
                Alignment.Center,
            ) {
                TableFelt()
                Text(
                    stringResource(R.string.game_table_suit), Modifier.clearAndSetSemantics {},
                    color = Color.White.copy(alpha = 0.1f), fontSize = 46.sp,
                )
            }
            val positions = seatPositions(game.players.size)
            game.players.forEachIndexed { i, player ->
                val x = (width / 2 + width * SEAT_RADIUS_X * positions[i].x).coerceIn(SeatHalfWidth, width - SeatHalfWidth)
                val y = height / 2 + height * SEAT_RADIUS_Y * positions[i].y
                PlayerSeat(player, game.roles.of(player.id), game.settings.chipTrackingEnabled, Modifier.centredAt(x, y))
            }
        }
    }
}

private fun Roles.of(playerId: Long): List<Role> = buildList {
    if (dealerId == playerId) add(Role.DEALER)
    if (smallBlindId == playerId) add(Role.SMALL_BLIND)
    if (bigBlindId == playerId) add(Role.BIG_BLIND)
}

/** Places the element so that its centre lies at ([x], [y]) of the parent. */
private fun Modifier.centredAt(x: Dp, y: Dp) = layout { measurable, constraints ->
    val p = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    layout(p.width, p.height) { p.place(x.roundToPx() - p.width / 2, y.roundToPx() - p.height / 2) }
}

@Composable
private fun Legend() {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
    ) {
        listOf(
            DealerColor to R.string.role_dealer_description,
            SmallBlindColor to R.string.role_small_blind_description,
            BigBlindColor to R.string.role_big_blind_description,
        ).forEach { (color, label) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).background(color, CircleShape))
                Spacer(Modifier.width(5.dp))
                Text(stringResource(label), color = TextMuted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun NextHandButton(canAdvance: Boolean, onNextHand: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onNextHand()
        },
        enabled = canAdvance,
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 30.dp).height(54.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = TextPrimary, contentColor = Background,
            disabledContainerColor = SurfaceColor, disabledContentColor = TextFaint,
        ),
    ) {
        Text(stringResource(R.string.game_next_hand), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    }
}
