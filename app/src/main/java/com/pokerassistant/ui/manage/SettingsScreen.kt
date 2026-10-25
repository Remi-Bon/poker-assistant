package com.pokerassistant.ui.manage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.domain.GameError
import com.pokerassistant.domain.Settings
import com.pokerassistant.ui.components.formatStack
import com.pokerassistant.ui.setup.SettingsFields
import com.pokerassistant.ui.setup.SettingsFormState
import com.pokerassistant.ui.theme.Background
import com.pokerassistant.ui.theme.TextMuted
import com.pokerassistant.ui.theme.TextPrimary
import com.pokerassistant.ui.toMessageRes

/**
 * In-game settings: same fields as the setup screen, the starting stack shown read-only. After the form's own
 * numeric checks, [onChange] receives the new settings (starting stack unchanged) and returns the domain errors
 * (empty when accepted), shown above the save button.
 */
@Composable
fun SettingsScreen(settings: Settings, onChange: (Settings) -> List<GameError>, onBack: () -> Unit) {
    val form = remember { SettingsFormState.from(settings) }
    var errors by remember { mutableStateOf(emptyList<Int>()) }

    fun save() {
        val local = form.errors(showStartingStack = false)
        errors = local.ifEmpty { onChange(form.toSettings()).map { it.toMessageRes() }.distinct() }
    }

    Column(Modifier.fillMaxSize().background(Background).safeDrawingPadding().padding(horizontal = 20.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.game_action_settings),
                modifier = Modifier.padding(top = 24.dp),
                color = TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold,
            )
            Text(
                stringResource(R.string.settings_screen_starting_stack, formatStack(settings.startingStack)),
                modifier = Modifier.padding(bottom = 8.dp), color = TextMuted, fontSize = 14.sp,
            )
            SettingsFields(form, showStartingStack = false)
        }
        ErrorLines(errors)
        Button(
            ::save,
            Modifier.fillMaxWidth().padding(top = 12.dp).heightIn(min = 54.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = TextPrimary, contentColor = Background),
        ) { Text(stringResource(R.string.settings_save), fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
        BackButton(onBack)
    }
}
