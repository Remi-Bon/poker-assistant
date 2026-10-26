package com.pokerassistant.ui.rules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokerassistant.ui.components.GlassCard
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.InkSoft

/** One glass card per rule; [tag] marks the tab content. */
@Composable
fun RuleCardsTab(cards: List<RuleCard>, tag: String) {
    Column(Modifier.fillMaxWidth().testTag(tag), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        cards.forEach { card ->
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(start = 12.dp, top = 11.dp, end = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(card.title), color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    card.lines.forEach { Text(stringResource(it), color = InkSoft, fontSize = 13.sp) }
                }
            }
        }
    }
}
