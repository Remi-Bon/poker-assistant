package com.pokerassistant.ui

import android.media.RingtoneManager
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.toMutableStateList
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
import com.pokerassistant.data.ChipCaseStore
import com.pokerassistant.data.SavedSetup
import com.pokerassistant.data.SetupStore
import com.pokerassistant.domain.Game
import com.pokerassistant.domain.GameError
import com.pokerassistant.domain.GameSummary
import com.pokerassistant.domain.Settings
import com.pokerassistant.domain.activePlayers
import com.pokerassistant.domain.levelAt
import com.pokerassistant.domain.levelIndexAt
import com.pokerassistant.domain.msUntilNextLevel
import com.pokerassistant.domain.summary
import com.pokerassistant.domain.winner
import com.pokerassistant.share.FetchResult
import com.pokerassistant.share.GameHost
import com.pokerassistant.share.HandReport
import com.pokerassistant.share.JoinResult
import com.pokerassistant.share.SendResult
import com.pokerassistant.share.fetchGame
import com.pokerassistant.share.joinGame
import com.pokerassistant.share.sendReport
import com.pokerassistant.ui.components.GlassCard
import com.pokerassistant.ui.game.GameOverScreen
import com.pokerassistant.ui.game.GameScreen
import com.pokerassistant.ui.game.SidePotsScreen
import com.pokerassistant.ui.hand.HandResultScreen
import com.pokerassistant.ui.manage.PlayersScreen
import com.pokerassistant.ui.manage.SettingsScreen
import com.pokerassistant.ui.rules.RulesScreen
import com.pokerassistant.ui.setup.ChipsScreen
import com.pokerassistant.ui.setup.SettingsFormState
import com.pokerassistant.ui.setup.SetupScreen
import com.pokerassistant.ui.share.GuestScreen
import com.pokerassistant.ui.share.JoinScreen
import com.pokerassistant.ui.share.ShareScreen
import com.pokerassistant.ui.theme.GradientBackground
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.InkSoft
import kotlinx.coroutines.delay

sealed interface Screen {
    data object Setup : Screen
    data object Game : Screen
    data object HandResult : Screen
    data object Players : Screen
    data object Settings : Screen
    data object Rules : Screen
    data object Chips : Screen
    data object Share : Screen
    data object Join : Screen
    data object SidePots : Screen
}

private val NoGameNeeded = setOf(Screen.Rules, Screen.Chips, Screen.Join, Screen.SidePots)
private const val REFRESH_MS = 2000L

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
    val host = remember { GameHost(view.context.applicationContext) { viewModel.game.value } }
    DisposableEffect(Unit) { onDispose(host::stop) }
    val shareInfo by host.info.collectAsState()
    val reports by host.reports.collectAsState()
    LaunchedEffect(game?.handNumber) { host.keepReportsOf(game?.handNumber) }
    // Guest side: the game joined on another phone, refreshed while it is joined, whatever the screen.
    var joined by remember { mutableStateOf<JoinResult.Joined?>(null) }
    var joinedGame by remember { mutableStateOf<Game?>(null) }
    var joinedReports by remember { mutableStateOf(emptyList<HandReport>()) }
    var joinedSummary by remember { mutableStateOf<GameSummary?>(null) }
    var joinedAs by remember { mutableStateOf<Long?>(null) } // player the guest said they are
    var joinedLost by remember { mutableStateOf(false) }
    var joinError by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(joined) {
        val from = joined ?: return@LaunchedEffect
        while (true) {
            when (val result = fetchGame(from.address, from.code)) {
                is FetchResult.Ok -> {
                    joinedGame = result.game
                    joinedReports = result.reports
                    joinedSummary = result.summary
                    if (result.game?.players?.none { it.id == joinedAs } != false) joinedAs = null
                    joinedLost = false
                }
                FetchResult.Unreachable -> joinedLost = true
                else -> { // sharing was restarted with another code
                    joinError = R.string.join_wrong_code
                    joined = null
                }
            }
            delay(REFRESH_MS)
        }
    }
    // Timed levels: a sound when the blinds are about to rise, on whatever screen the host is.
    LaunchedEffect(game?.levelStartedAt, game?.pausedAt, game?.settings?.minutesPerLevel, game?.winner == null) {
        val timedGame = game?.takeIf { it.winner == null && it.pausedAt == 0L } ?: return@LaunchedEffect
        val left = timedGame.msUntilNextLevel(System.currentTimeMillis())?.takeIf { it > 0 } ?: return@LaunchedEffect
        delay(left)
        val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        if (sound != null) RingtoneManager.getRingtone(view.context, sound)?.play()
    }
    // Kept here so the setup form survives a visit to the rules, and starts from the previous game's players and settings.
    // Saved at every edit, so it also survives closing the app.
    val setupStore = remember { SetupStore(view.context) }
    val savedSetup = remember { setupStore.load() }
    val setupNames = remember { (savedSetup?.names ?: listOf("", "")).toMutableStateList() }
    var setupForm by remember { mutableStateOf(SettingsFormState.from(savedSetup?.settings ?: Settings())) }
    LaunchedEffect(Unit) {
        snapshotFlow { SavedSetup(setupNames.toList(), setupForm.toSettings()) }.collect(setupStore::save)
    }
    val chipCase = remember { ChipCaseStore(view.context) }
    val tick: () -> Unit = onHaptic ?: { view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); Unit }

    fun go(to: Screen) {
        error = null
        screen = to
    }

    fun leave() {
        joined = null
        joinError = null
        go(Screen.Game)
    }

    fun finishWithoutResult() {
        val errors = viewModel.finishHand(null)
        if (errors.isEmpty()) tick()
        error = errors.firstOrNull()?.let(GameError::toMessageRes)
        screen = Screen.Game
    }

    val current = game
    val shown = if (current == null && screen !in NoGameNeeded) Screen.Setup else screen
    val winner = current?.winner
    val backToGame = { go(if (joined != null) Screen.Join else Screen.Game) }
    BackHandler(enabled = shown != Screen.Game && shown != Screen.Setup) { if (shown == Screen.Join) leave() else backToGame() }

    val levelIndex = (if (joined != null) joinedGame else current)?.let { it.settings.levelIndexAt(it.handNumber) } ?: 0
    GradientBackground(levelIndex) {
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            when {
                shown == Screen.Rules -> RulesScreen(onBack = backToGame)
                shown == Screen.SidePots -> SidePotsScreen(
                    (if (joined != null) joinedGame else current)?.activePlayers().orEmpty(), onBack = backToGame,
                )
                shown == Screen.Join -> if (joined == null) {
                    JoinScreen(
                        joinError, join = { code, address -> joinGame(view.context, code, address) },
                        onJoined = {
                            joinedGame = null
                            joinedReports = emptyList()
                            joinedSummary = null
                            joinedAs = null
                            joinedLost = false
                            joinError = null
                            joined = it
                        },
                        onBack = ::leave,
                    )
                } else {
                    GuestScreen(
                        joinedGame, joinedLost, onOpenRules = { go(Screen.Rules) }, onLeave = ::leave,
                        me = joinedAs, myReport = joinedReports.firstOrNull { it.player == joinedAs }, onPickMe = { joinedAs = it },
                        send = { report ->
                            val to = joined
                            if (to == null) SendResult.UNREACHABLE
                            else sendReport(to.address, to.code, report).also {
                                // Shown at once; the next refresh brings the host's own list.
                                if (it == SendResult.SENT) joinedReports = joinedReports.filter { r -> r.player != report.player } + report
                            }
                        },
                        onOpenPots = { go(Screen.SidePots) }, summary = joinedSummary,
                    )
                }
                shown == Screen.Share -> ShareScreen(
                    shareInfo, onStart = host::start, onStop = host::stop, onJoinOther = { go(Screen.Join) }, onBack = { go(Screen.Game) },
                )
                shown == Screen.Chips -> ChipsScreen(
                    chipCase.load(), players = setupNames.size, onCaseChange = chipCase::save,
                    onUse = {
                        setupForm.use(it)
                        go(Screen.Setup)
                    },
                    onBack = { go(Screen.Setup) },
                    rebuys = setupForm.rebuysToPlan(setupNames.size), onRebuysChange = { setupForm.rebuys = it },
                )
                current == null || shown == Screen.Setup -> SetupScreen({ go(Screen.Rules) }, { go(Screen.Chips) }, { go(Screen.Join) }, setupNames, setupForm) { names, settings ->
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
                    reports = reports.filterValues { it.hand == current.handNumber },
                    blinds = current.settings.levelAt(current.handNumber).let {
                        mapOf(current.roles.smallBlindId to it.smallBlind, current.roles.bigBlindId to it.bigBlind)
                    },
                )
                shown == Screen.Players -> PlayersScreen(
                    current, viewModel::addPlayer, viewModel::setPlayerStatus, viewModel::setStack, viewModel::movePlayer, onBack = { go(Screen.Game) },
                    onRebuy = viewModel::rebuy,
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
                    winner, onUndo = if (current.history.isEmpty()) null else ({ confirmUndo = true }),
                    onNewGame = { confirmNewGame = true }, onOpenPlayers = { go(Screen.Players) }, levelIndex = levelIndex,
                    summary = remember(current) { current.summary() },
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
                                onShare = { go(Screen.Share) },
                                shareCode = shareInfo?.code,
                                reportCount = reports.values.count { it.hand == current.handNumber },
                                onOpenPots = { go(Screen.SidePots) },
                                onPause = { viewModel.togglePause() },
                                onRebuy = { id -> error = viewModel.rebuy(id).firstOrNull()?.toMessageRes() },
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
                    viewModel.game.value?.let { old ->
                        setupNames.clear()
                        // An eliminated player may have come back under the same name: keep one.
                        setupNames.addAll(old.players.map { it.name }.distinctBy { it.lowercase() })
                        while (setupNames.size < 2) setupNames.add("")
                        setupForm = SettingsFormState.from(old.settings)
                    }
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
