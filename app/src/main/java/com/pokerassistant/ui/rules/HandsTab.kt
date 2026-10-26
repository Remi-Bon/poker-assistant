package com.pokerassistant.ui.rules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokerassistant.ui.components.GlassCard
import com.pokerassistant.ui.components.PlayingCard
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.InkSoft

@Composable
fun HandsTab() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        handExamples.forEachIndexed { i, hand ->
            GlassCard(Modifier.fillMaxWidth()) {
                // Padding lives inside the card so the glass fill covers it.
                Column(Modifier.padding(start = 12.dp, top = 11.dp, end = 12.dp, bottom = 12.dp)) {
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text("${i + 1}", Modifier.widthIn(min = 14.dp), color = Ink, fontSize = 11.sp)
                        Text(stringResource(hand.name), color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(hand.definition), Modifier.weight(1f), color = InkSoft, fontSize = 10.5.sp, textAlign = TextAlign.End)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        hand.cards.forEachIndexed { k, face -> PlayingCard(face, dimmed = k >= hand.counted) }
                    }
                }
            }
        }
    }
}
