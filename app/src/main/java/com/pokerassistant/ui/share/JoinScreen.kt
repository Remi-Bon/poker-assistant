package com.pokerassistant.ui.share

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.domain.Game
import com.pokerassistant.domain.GameSummary
import com.pokerassistant.domain.levelIndexAt
import com.pokerassistant.domain.winner
import com.pokerassistant.share.HandReport
import com.pokerassistant.share.HostAddress
import com.pokerassistant.share.JoinResult
import com.pokerassistant.share.SendResult
import com.pokerassistant.ui.components.GlassButton
import com.pokerassistant.ui.components.GlassTextField
import com.pokerassistant.ui.components.PrimaryButton
import com.pokerassistant.ui.components.ScreenTitle
import com.pokerassistant.ui.components.digitsOnly
import com.pokerassistant.ui.components.fadingVerticalScroll
import com.pokerassistant.ui.game.GameOverScreen
import com.pokerassistant.ui.game.GameScreen
import com.pokerassistant.ui.hand.reportText
import com.pokerassistant.ui.manage.BackButton
import com.pokerassistant.ui.manage.ErrorLines
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.InkSoft
import kotlinx.coroutines.launch

private const val CODE_LENGTH = 4

/** Guest side: the code is enough when the game can be found by itself; otherwise the host's address is typed too. */
@Composable
fun JoinScreen(
    @StringRes initialError: Int?, join: suspend (code: String, address: HostAddress?) -> JoinResult,
    onJoined: (JoinResult.Joined) -> Unit, onBack: () -> Unit,
) {
    var code by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(initialError) }
    var searching by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun submit() {
        val host = HostAddress.parse(address)
        if (host == null && address.isNotBlank()) {
            error = R.string.join_bad_address
            return
        }
        error = null
        searching = true
        scope.launch {
            val result = join(code, host)
            searching = false
            when (result) {
                is JoinResult.Joined -> onJoined(result)
                JoinResult.WrongCode -> error = R.string.join_wrong_code
                JoinResult.TooManyTries -> error = R.string.join_too_many_tries
                JoinResult.NotFound -> error = if (host == null) R.string.join_not_found else R.string.join_unreachable
            }
        }
    }

    // The gradient is drawn by the app root: no background here.
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Column(
            Modifier.weight(1f).fadingVerticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ScreenTitle(stringResource(R.string.join_title), Modifier.padding(top = 26.dp))
            Text(stringResource(R.string.join_hint), color = InkSoft, fontSize = 14.sp)
            GlassTextField(
                code, { code = digitsOnly(it).take(CODE_LENGTH) }, stringResource(R.string.join_code),
                Modifier.fillMaxWidth().testTag("join-code"), KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = error == R.string.join_wrong_code,
            )
            GlassTextField(
                address, { address = it }, stringResource(R.string.join_address),
                Modifier.fillMaxWidth().testTag("join-address"), KeyboardOptions(keyboardType = KeyboardType.Uri),
                isError = error == R.string.join_bad_address || error == R.string.join_unreachable,
            )
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            ErrorLines(listOfNotNull(error))
            PrimaryButton(
                stringResource(if (searching) R.string.join_searching else R.string.join_button), ::submit,
                Modifier.fillMaxWidth().padding(top = 12.dp), enabled = code.length == CODE_LENGTH && !searching,
            )
            BackButton(onBack)
        }
    }
}

/**
 * The host's game. [game] is null while the host is setting one up; [lost] = the last refresh failed. The only thing a
 * guest can change is to announce what they ([me]) won or paid; [myReport] is what the host received.
 */
@Composable
fun GuestScreen(
    game: Game?, lost: Boolean, onOpenRules: () -> Unit, onLeave: () -> Unit,
    me: Long? = null, myReport: HandReport? = null, onPickMe: (Long) -> Unit = {},
    send: suspend (HandReport) -> SendResult = { SendResult.UNREACHABLE },
    onOpenPots: (() -> Unit)? = null, summary: GameSummary? = null,
) {
    val winner = game?.winner
    val canReport = game != null && winner == null && game.settings.chipTrackingEnabled
    var reporting by remember { mutableStateOf(false) }
    if (reporting && canReport) {
        key(game!!.handNumber) { ReportScreen(game, me, onPickMe, send, onClose = { reporting = false }) }
        return
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Box(Modifier.padding(horizontal = 20.dp)) { if (lost) ErrorLines(listOf(R.string.join_lost)) }
        Box(Modifier.weight(1f)) {
            when {
                game == null -> Column(Modifier.padding(horizontal = 20.dp)) {
                    ScreenTitle(stringResource(R.string.join_waiting), Modifier.padding(top = 26.dp))
                }
                winner != null -> GameOverScreen(winner, onUndo = null, onNewGame = null, levelIndex = game.settings.levelIndexAt(game.handNumber), summary = summary)
                else -> GameScreen(
                    game, canAdvance = false, onNextHand = null, onOpenRules = onOpenRules,
                    onOpenPlayers = null, onOpenSettings = null, onUndo = null, onOpenPots = onOpenPots,
                )
            }
        }
        if (canReport) {
            if (myReport != null) {
                Text(
                    reportText(myReport) + "\n" + stringResource(R.string.report_sent),
                    Modifier.padding(horizontal = 20.dp, vertical = 4.dp), color = Ink, fontSize = 14.sp,
                )
            }
            PrimaryButton(
                stringResource(if (myReport == null) R.string.report_open else R.string.report_correct), { reporting = true },
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            )
        }
        GlassButton(stringResource(R.string.join_leave), onLeave, Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp))
    }
}
