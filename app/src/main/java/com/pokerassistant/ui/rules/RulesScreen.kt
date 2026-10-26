package com.pokerassistant.ui.rules

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.ui.components.GlassCard
import com.pokerassistant.ui.manage.BackButton
import com.pokerassistant.ui.theme.GlassFill
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.OnInk

@Composable
fun RulesScreen(onBack: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(RulesTab.MAINS) }
    // The gradient is drawn by the app root: no background here.
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Text(
            stringResource(R.string.rules_title),
            modifier = Modifier.padding(start = 20.dp, top = 26.dp).semantics { heading() },
            color = Ink, fontSize = 34.sp, fontWeight = FontWeight.ExtraLight,
        )
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            RulesTab.entries.forEach { TabPill(it, selected = it == tab) { tab = it } }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 4.dp)) {
            when (tab) {
                RulesTab.MAINS -> HandsTab()
                RulesTab.DEROULE -> PlaceholderTab("tab-deroule")
                RulesTab.RELANCES -> PlaceholderTab("tab-relances")
                RulesTab.CAS_DURS -> PlaceholderTab("tab-cas-durs")
            }
        }
        Box(Modifier.padding(horizontal = 20.dp)) { BackButton(onBack) }
    }
}

@Composable
private fun TabPill(tab: RulesTab, selected: Boolean, onSelect: () -> Unit) {
    // The outer box gives the 48 dp touch target; the visible pill is smaller.
    Box(
        Modifier.heightIn(min = 48.dp).selectable(selected, role = Role.Tab, onClick = onSelect),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            tab.label,
            Modifier.background(if (selected) Ink else GlassFill, RoundedCornerShape(15.dp)).padding(horizontal = 11.dp, vertical = 6.dp),
            color = if (selected) OnInk else Ink, fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

// Filled in by the next task.
@Composable
private fun PlaceholderTab(tag: String) {
    GlassCard(Modifier.fillMaxWidth().heightIn(min = 80.dp).testTag(tag)) {}
}
