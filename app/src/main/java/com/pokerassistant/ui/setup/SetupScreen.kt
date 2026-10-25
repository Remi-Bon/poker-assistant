package com.pokerassistant.ui.setup

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.domain.GameError
import com.pokerassistant.domain.Settings
import com.pokerassistant.ui.toMessageRes
import com.pokerassistant.ui.theme.Background
import com.pokerassistant.ui.theme.ErrorColor
import com.pokerassistant.ui.theme.SurfaceBorder
import com.pokerassistant.ui.theme.TextFaint
import com.pokerassistant.ui.theme.TextMuted
import com.pokerassistant.ui.theme.TextPrimary

private const val MIN_PLAYERS = 2
private const val MAX_PLAYERS = 10
private const val MAX_NAME_LENGTH = 16

/**
 * New-game form: player names in seat order (the first one deals first) and the game settings. After the
 * form's own numeric checks, [onStart] receives the trimmed names and returns the domain errors (empty when the
 * game was created), which are shown under the form.
 */
@Composable
fun SetupScreen(onStart: (names: List<String>, settings: Settings) -> List<GameError>) {
    val names = remember { mutableStateListOf("", "") }
    val form = remember { SettingsFormState.from() }
    var errors by remember { mutableStateOf(emptyList<Int>()) }

    fun start() {
        val local = form.errors(showStartingStack = true)
        errors = local.ifEmpty { onStart(names.map { it.trim() }, form.toSettings()).map { it.toMessageRes() }.distinct() }
    }

    fun move(from: Int, to: Int) {
        names.add(to, names.removeAt(from))
    }

    Column(Modifier.fillMaxSize().background(Background).safeDrawingPadding().padding(horizontal = 20.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.setup_title),
                modifier = Modifier.padding(top = 24.dp),
                color = TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold,
            )
            Text(
                stringResource(R.string.setup_players_hint),
                modifier = Modifier.padding(bottom = 8.dp), color = TextMuted, fontSize = 14.sp,
            )
            names.forEachIndexed { i, name ->
                val label = stringResource(R.string.setup_player_label, i + 1)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        name, { names[i] = it.take(MAX_NAME_LENGTH) },
                        modifier = Modifier.weight(1f).testTag("name-$i"),
                        label = { Text(label) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors(),
                    )
                    RowButton(R.string.setup_move_up, R.string.setup_move_up_glyph, label, enabled = i > 0) { move(i, i - 1) }
                    RowButton(R.string.setup_move_down, R.string.setup_move_down_glyph, label, enabled = i < names.lastIndex) {
                        move(i, i + 1)
                    }
                    RowButton(R.string.setup_remove_player, R.string.setup_remove_glyph, label, enabled = names.size > MIN_PLAYERS) {
                        names.removeAt(i)
                    }
                }
            }
            TextButton(
                { names.add("") }, Modifier.heightIn(min = 48.dp), enabled = names.size < MAX_PLAYERS,
                colors = ButtonDefaults.textButtonColors(contentColor = TextPrimary, disabledContentColor = TextFaint),
            ) { Text(stringResource(R.string.setup_add_player), fontSize = 14.sp, fontWeight = FontWeight.Medium) }
            SettingsFields(form, showStartingStack = true, Modifier.padding(top = 16.dp))
        }
        errors.forEach {
            Text(
                stringResource(it),
                modifier = Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                color = ErrorColor, fontSize = 14.sp,
            )
        }
        Button(
            onClick = ::start,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 12.dp).height(54.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = TextPrimary, contentColor = Background),
        ) { Text(stringResource(R.string.setup_start), fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
    }
}

/** 48dp glyph button; its accessibility label is [description] formatted with the row's player [label]. */
@Composable
internal fun RowButton(
    @StringRes description: Int, @StringRes glyph: Int, label: String, enabled: Boolean, onClick: () -> Unit,
) {
    val text = stringResource(description, label)
    TextButton(
        onClick, Modifier.size(48.dp).semantics { contentDescription = text }, enabled = enabled,
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = TextPrimary, disabledContentColor = SurfaceBorder),
    ) { Text(stringResource(glyph), fontSize = 18.sp) }
}
