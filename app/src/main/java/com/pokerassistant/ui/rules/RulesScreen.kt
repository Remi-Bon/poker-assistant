package com.pokerassistant.ui.rules

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.ui.manage.BackButton
import com.pokerassistant.ui.theme.Background
import com.pokerassistant.ui.theme.TextPrimary
import com.pokerassistant.ui.theme.TextSecondary

@Composable
fun RulesScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Background).safeDrawingPadding().padding(horizontal = 20.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(
                stringResource(R.string.rules_title),
                modifier = Modifier.padding(top = 24.dp),
                color = TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold,
            )
            rulesSections.forEach { section ->
                Text(
                    section.title,
                    modifier = Modifier.padding(top = 24.dp, bottom = 8.dp).semantics { heading() },
                    color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    section.lines.forEach { Text(it, color = TextSecondary, fontSize = 16.sp) }
                }
            }
        }
        BackButton(onBack)
    }
}
