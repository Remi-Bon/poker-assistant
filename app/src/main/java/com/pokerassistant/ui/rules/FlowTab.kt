package com.pokerassistant.ui.rules

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokerassistant.ui.components.CardSize
import com.pokerassistant.ui.components.GlassCard
import com.pokerassistant.ui.components.PlayingCard
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.InkSoft
import com.pokerassistant.ui.theme.OnInk

/** Chip level used for the card backs: the rules screen has no game level of its own. */
private const val BackLevelIndex = 4

@Composable
fun FlowTab() {
    Column(Modifier.fillMaxWidth().testTag("tab-deroule")) {
        flowSteps.forEachIndexed { i, step -> FlowStepRow(i, step, last = i == flowSteps.lastIndex) }
    }
}

@Composable
private fun FlowStepRow(index: Int, step: FlowStep, last: Boolean) {
    // The rail stretches to the card's height so the connector reaches the next dot.
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.width(26.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.padding(top = 2.dp).size(26.dp).background(OnInk, CircleShape), contentAlignment = Alignment.Center) {
                Text("${index + 1}", color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            if (!last) Box(Modifier.weight(1f).width(2.dp).background(Ink.copy(alpha = 0.15f)))
        }
        GlassCard(Modifier.weight(1f).padding(bottom = if (last) 0.dp else 10.dp).testTag("flow-step-$index")) {
            Column(Modifier.padding(start = 12.dp, top = 10.dp, end = 12.dp, bottom = 12.dp)) {
                Text(stringResource(step.title), color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                step.lines.forEach { Text(stringResource(it), Modifier.padding(top = 3.dp), color = InkSoft, fontSize = 14.sp) }
                Row(Modifier.padding(top = 9.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (step.holeCards) {
                        repeat(2) { PlayingCard(null, size = CardSize.Small, levelIndex = BackLevelIndex) }
                    } else {
                        exampleBoard.forEachIndexed { k, face ->
                            if (k < step.board) PlayingCard(face, size = CardSize.Small) else EmptySlot()
                        }
                    }
                }
            }
        }
    }
}

/** Dashed outline, same size as a small card, for a board card not dealt yet. */
@Composable
private fun EmptySlot() {
    Box(
        Modifier.size(CardSize.Small.width, CardSize.Small.height).drawBehind {
            val stroke = 1.5.dp.toPx()
            drawRoundRect(
                color = Ink.copy(alpha = 0.4f),
                topLeft = Offset(stroke / 2, stroke / 2),
                size = Size(size.width - stroke, size.height - stroke),
                cornerRadius = CornerRadius(5.dp.toPx()),
                style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))),
            )
        },
    )
}
