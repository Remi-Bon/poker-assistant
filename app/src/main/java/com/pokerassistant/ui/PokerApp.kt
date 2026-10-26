package com.pokerassistant.ui

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.domain.GameError
import com.pokerassistant.domain.activePlayers
import com.pokerassistant.domain.levelIndexAt
import com.pokerassistant.domain.winner
import com.pokerassistant.ui.components.GlassCard
import com.pokerassistant.ui.game.GameOverScreen
import com.pokerassistant.ui.game.GameScreen
import com.pokerassistant.ui.hand.HandResultScreen
import com.pokerassistant.ui.manage.PlayersScreen
import com.pokerassistant.ui.manage.SettingsScreen
import com.pokerassistant.ui.rules.RulesScreen
import com.pokerassistant.ui.setup.SetupScreen
import com.pokerassistant.ui.theme.GradientBackground
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.InkSoft

sealed interface Screen {
    data object Setup : Screen
    data object Game : Screen
    data object HandResult : Screen
    data object Players : Screen
    data object Settings : Screen
    data object Rules : Screen
}

/**
 * The whole app: one screen at a time, chosen by a plain state (no navigation library).
 * [onHaptic] is called once per finished hand; by default a light tick on the view.
 */
@Composable
fun PokerApp(viewModel: GameViewModel, onHaptic: (() -> Unit)? = null) {
    val game by viewModel.game.collectAsState()
    var screen by remember { mutableStateOf<Screen>(if (viewModel.game.value != null) Screen.Game else Screen.Setup) }
    var error by remember { mutableStateOf<Int?>(null) } // message of the last rejected direct hand, cleared by the next action
    var confirmNewGame by remember { mutableStateOf(false) }
    var confirmUndo by remember { mutableStateOf(false) }
    val view = LocalView.current
    val tick: () -> Unit = onHaptic ?: { view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); Unit }

    fun go(to: Screen) {
        error = null
        screen = to
    }

    fun finishWithoutResult() {
        val errors = viewModel.finishHand(null)
        if (errors.isEmpty()) tick()
        error = errors.firstOrNull()?.let(GameError::toMessageRes)
        screen = Screen.Game
    }

    val current = game
    val shown = if (current == null && screen != Screen.Rules) Screen.Setup else screen // rules are readable without a game
    val winner = current?.winner
    BackHandler(enabled = shown != Screen.Game && shown != Screen.Setup) { go(Screen.Game) }

    val levelIndex = current?.let { it.settings.levelIndexAt(it.handNumber) } ?: 0
    GradientBackground(levelIndex) {
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            when {
                shown == Screen.Rules -> RulesScreen(onBack = { go(Screen.Game) })
                current == null || shown == Screen.Setup -> SetupScreen(onOpenRules = { go(Screen.Rules) }) { names, settings ->
                    viewModel.startNewGame(names, settings).also { if (it.isEmpty()) go(Screen.Game) }
                }
                shown == Screen.HandResult -> HandResultScreen(
                    current.players,
                    onValidate = { result ->
                        viewModel.finishHand(result).also {
                            if (it.isEmpty()) {
                                tick()
                                go(Screen.Game)
                            }
                        }
                    },
                    onSkip = ::finishWithoutResult,
                    onCancel = { go(Screen.Game) },
                )
                shown == Screen.Players -> PlayersScreen(
                    current, viewModel::addPlayer, viewModel::setPlayerStatus, viewModel::movePlayer, onBack = { go(Screen.Game) },
                )
                shown == Screen.Settings -> Column {
                    Box(Modifier.weight(1f)) {
                        SettingsScreen(
                            current.settings,
                            onChange = { settings -> viewModel.updateSettings(settings).also { if (it.isEmpty()) go(Screen.Game) } },
                            onBack = { go(Screen.Game) },
                        )
                    }
                    NewGameAction { confirmNewGame = true }
                }
                winner != null -> GameOverScreen(
                    winner, onUndo = { confirmUndo = true }, onNewGame = { confirmNewGame = true }, levelIndex = levelIndex,
                )
                else -> {
                    val canAdvance = current.activePlayers().size >= 2 && winner == null
                    val banner = error ?: if (canAdvance) null else R.string.game_hint_two_players
                    Column {
                        if (banner != null) Banner(banner)
                        Box(Modifier.weight(1f)) {
                            GameScreen(
                                current,
                                canAdvance = canAdvance,
                                onNextHand = {
                                    if (current.settings.chipTrackingEnabled) go(Screen.HandResult) else finishWithoutResult()
                                },
                                onOpenRules = { go(Screen.Rules) },
                                onOpenPlayers = { go(Screen.Players) },
                                onOpenSettings = { go(Screen.Settings) },
                                onUndo = if (current.history.isEmpty()) null else ({ confirmUndo = true }),
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmUndo) {
        AlertDialog(
            onDismissRequest = { confirmUndo = false },
            title = { Text(stringResource(R.string.undo_confirm_title)) },
            text = { Text(stringResource(R.string.undo_confirm_note)) },
            confirmButton = {
                TextButton({
                    confirmUndo = false
                    error = null
                    viewModel.undo()
                }, colors = InkButton) { Text(stringResource(R.string.game_over_undo)) }
            },
            dismissButton = { TextButton({ confirmUndo = false }, colors = InkButton) { Text(stringResource(R.string.new_game_dismiss)) } },
            containerColor = DialogContainer,
            titleContentColor = Ink,
            textContentColor = InkSoft,
        )
    }

    if (confirmNewGame) {
        AlertDialog(
            onDismissRequest = { confirmNewGame = false },
            title = { Text(stringResource(R.string.new_game_confirm_title)) },
            confirmButton = {
                TextButton({
                    confirmNewGame = false
                    viewModel.abandonGame()
                    go(Screen.Setup)
                }, colors = InkButton) { Text(stringResource(R.string.new_game_confirm)) }
            },
            dismissButton = { TextButton({ confirmNewGame = false }, colors = InkButton) { Text(stringResource(R.string.new_game_dismiss)) } },
            containerColor = DialogContainer,
            titleContentColor = Ink,
        )
    }
}

@Composable
private fun Banner(@StringRes message: Int) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
        GlassCard {
            Text(
                stringResource(message),
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                color = InkSoft, fontSize = 13.sp, textAlign = TextAlign.Center,
            )
        }
    }
}

internal val DialogContainer = Color(0xFFF7F9FD)
internal val InkButton @Composable get() = ButtonDefaults.textButtonColors(contentColor = Ink)

@Composable
private fun NewGameAction(onClick: () -> Unit) {
    TextButton(
        onClick,
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 12.dp).heightIn(min = 48.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = InkSoft),
    ) { Text(stringResource(R.string.new_game), fontSize = 15.sp, fontWeight = FontWeight.Medium) }
}
