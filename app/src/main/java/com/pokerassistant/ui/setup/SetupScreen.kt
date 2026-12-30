package com.pokerassistant.ui.setup

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import com.pokerassistant.ui.components.fadingVerticalScroll
import com.pokerassistant.ui.components.GlassButton
import com.pokerassistant.ui.components.GlassTextField
import com.pokerassistant.ui.components.LabelOverhang
import com.pokerassistant.ui.components.PrimaryButton
import com.pokerassistant.ui.components.ScreenTitle
import com.pokerassistant.ui.theme.ErrorInk
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.InkSoft
import com.pokerassistant.ui.DialogContainer
import com.pokerassistant.ui.InkButton
import com.pokerassistant.ui.toMessageRes

private const val MIN_PLAYERS = 2
private const val MAX_PLAYERS = 10
private const val MAX_NAME_LENGTH = 16

/**
 * New-game form: player names in seat order (the first one deals first) and the game settings. After the
 * form's own numeric checks, [onStart] receives the trimmed names and returns the domain errors (empty when the
 * game was created), which are shown under the form. The caller owns [names] and [form] to keep them between visits.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(
    onOpenRules: () -> Unit,
    onOpenChips: () -> Unit = {},
    onJoin: () -> Unit = {},
    names: SnapshotStateList<String> = remember { mutableStateListOf("", "") },
    form: SettingsFormState = remember { SettingsFormState.from() },
    onStart: (names: List<String>, settings: Settings) -> List<GameError>,
) {
    var errors by remember { mutableStateOf(emptyList<Int>()) }
    var refusals by remember { mutableStateOf(0) }

    var showPrivacy by remember { mutableStateOf(false) }
    var confirmBlanks by remember { mutableStateOf(false) }
    val res = LocalContext.current.resources
    fun seatName(i: Int) = res.getString(R.string.setup_player_label, i + 1)

    fun submit() {
        // A blank name becomes "Player <seat>".
        val seated = names.mapIndexed { i, n -> n.trim().ifEmpty { seatName(i) } }
        errors = onStart(seated, form.toSettings()).map { it.toMessageRes() }.distinct()
    }

    fun start() {
        errors = emptyList()
        if (form.errors(showStartingStack = true).isNotEmpty()) {
            refusals++ // shown on the fields
            return
        }
        if (names.any { it.isBlank() }) confirmBlanks = true else submit()
    }

    fun move(from: Int, to: Int) {
        names.add(to, names.removeAt(from))
    }

    // The gradient is drawn by the app root: no background here.
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Column(
            Modifier.weight(1f).fadingVerticalScroll(rememberScrollState()).padding(horizontal = 20.dp), // inside the fade layer: side shadows are not clipped
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ScreenTitle(stringResource(R.string.setup_title), Modifier.padding(top = 26.dp))
            Text(
                stringResource(R.string.setup_players_hint),
                modifier = Modifier.padding(bottom = 8.dp), color = InkSoft, fontSize = 14.sp,
            )
            names.forEachIndexed { i, name ->
                val label = stringResource(R.string.setup_player_label, i + 1)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassTextField(name, { names[i] = it.take(MAX_NAME_LENGTH) }, label, Modifier.weight(1f).testTag("name-$i"))
                    Row(Modifier.padding(top = LabelOverhang)) {
                        RowButton(R.string.setup_move_up, R.string.setup_move_up_glyph, label, enabled = i > 0) { move(i, i - 1) }
                        RowButton(R.string.setup_move_down, R.string.setup_move_down_glyph, label, enabled = i < names.lastIndex) {
                            move(i, i + 1)
                        }
                        RowButton(R.string.setup_remove_player, R.string.setup_remove_glyph, label, enabled = names.size > MIN_PLAYERS) {
                            names.removeAt(i)
                        }
                    }
                }
            }
            GlassButton(
                stringResource(R.string.setup_add_player), { names.add("") },
                Modifier.fillMaxWidth(), enabled = names.size < MAX_PLAYERS,
            )
            GlassButton(stringResource(R.string.setup_chips), onOpenChips, Modifier.fillMaxWidth().padding(top = 16.dp))
            SettingsFields(form, showStartingStack = true, Modifier.padding(top = 8.dp), refusals)
            TextButton({ showPrivacy = true }, colors = InkButton) { Text(stringResource(R.string.privacy_title)) }
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            errors.forEach {
                Text(
                    stringResource(it),
                    modifier = Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    color = ErrorInk, fontSize = 14.sp,
                )
            }
            PrimaryButton(stringResource(R.string.setup_start), ::start, Modifier.fillMaxWidth().padding(top = 12.dp))
            // Wraps on a second line when a large font leaves no room.
            FlowRow(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                LinkButton(R.string.join_title, onJoin)
                LinkButton(R.string.setup_rules_only, onOpenRules)
            }
        }
    }

    if (showPrivacy) {
        AlertDialog(
            onDismissRequest = { showPrivacy = false },
            title = { Text(stringResource(R.string.privacy_title)) },
            text = { Text(stringResource(R.string.privacy_text), Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = {
                TextButton({ showPrivacy = false }, colors = InkButton) { Text(stringResource(R.string.privacy_close)) }
            },
            containerColor = DialogContainer,
            titleContentColor = Ink,
            textContentColor = InkSoft,
        )
    }

    if (confirmBlanks) {
        val blank = names.indices.filter { names[it].isBlank() }.joinToString(", ") { seatName(it) }
        AlertDialog(
            onDismissRequest = { confirmBlanks = false },
            title = { Text(stringResource(R.string.setup_blank_title)) },
            text = { Text(stringResource(R.string.setup_blank_message, blank)) },
            confirmButton = {
                TextButton({
                    confirmBlanks = false
                    submit()
                }, colors = InkButton) { Text(stringResource(R.string.setup_blank_continue)) }
            },
            dismissButton = {
                TextButton({ confirmBlanks = false }, colors = InkButton) { Text(stringResource(R.string.setup_blank_edit)) }
            },
            containerColor = DialogContainer,
            titleContentColor = Ink,
            textContentColor = InkSoft,
        )
    }
}

@Composable
private fun LinkButton(@StringRes label: Int, onClick: () -> Unit) {
    TextButton(onClick, Modifier.heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 8.dp), colors = InkButton) {
        Text(stringResource(label), fontSize = 14.sp, fontWeight = FontWeight.Medium)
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
        colors = ButtonDefaults.textButtonColors(contentColor = Ink, disabledContentColor = InkSoft.copy(alpha = 0.4f)),
    ) { Text(stringResource(glyph), fontSize = 18.sp) }
}
