package com.pokerassistant.ui.manage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.domain.GameError
import com.pokerassistant.domain.Settings
import com.pokerassistant.ui.components.fadingVerticalScroll
import com.pokerassistant.ui.components.PrimaryButton
import com.pokerassistant.ui.components.ScreenTitle
import com.pokerassistant.ui.components.formatStack
import com.pokerassistant.ui.setup.SettingsFields
import com.pokerassistant.ui.setup.SettingsFormState
import com.pokerassistant.ui.theme.InkSoft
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
    var refusals by remember { mutableStateOf(0) }

    fun save() {
        errors = emptyList()
        if (form.errors(showStartingStack = false).isNotEmpty()) refusals++ // shown on the fields
        else errors = onChange(form.toSettings()).map { it.toMessageRes() }.distinct()
    }

    // The gradient is drawn by the app root: no background here.
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Column(
            Modifier.weight(1f).fadingVerticalScroll(rememberScrollState()).padding(horizontal = 20.dp), // inside the fade layer: side shadows are not clipped
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ScreenTitle(stringResource(R.string.game_action_settings), Modifier.padding(top = 26.dp))
            Text(
                stringResource(R.string.settings_screen_starting_stack, formatStack(settings.startingStack)),
                modifier = Modifier.padding(bottom = 8.dp), color = InkSoft, fontSize = 14.sp,
            )
            SettingsFields(form, showStartingStack = false, refusals = refusals)
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            ErrorLines(errors)
            PrimaryButton(stringResource(R.string.settings_save), ::save, Modifier.fillMaxWidth().padding(top = 12.dp))
            BackButton(onBack)
        }
    }
}
