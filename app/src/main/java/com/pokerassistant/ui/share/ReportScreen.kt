package com.pokerassistant.ui.share

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.domain.Game
import com.pokerassistant.domain.activePlayers
import com.pokerassistant.share.HandReport
import com.pokerassistant.share.SendResult
import com.pokerassistant.share.accepts
import com.pokerassistant.ui.components.GlassTextField
import com.pokerassistant.ui.components.PrimaryButton
import com.pokerassistant.ui.components.ScreenTitle
import com.pokerassistant.ui.components.digitsOnly
import com.pokerassistant.ui.components.fadingVerticalScroll
import com.pokerassistant.ui.manage.BackButton
import com.pokerassistant.ui.manage.ErrorLines
import com.pokerassistant.ui.theme.GlassFill
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.InkSoft
import com.pokerassistant.ui.theme.OnInk
import kotlinx.coroutines.launch

private enum class Kind(val label: Int) { WON(R.string.report_kind_won), PAID(R.string.report_kind_paid), NOTHING(R.string.report_kind_nothing) }

/** Guest side, end of a hand: who I am ([me], a player id), then what I won or paid. The host validates. */
@Composable
fun ReportScreen(game: Game, me: Long?, onPickMe: (Long) -> Unit, send: suspend (HandReport) -> SendResult, onClose: () -> Unit) {
    var kind by remember { mutableStateOf<Kind?>(null) }
    var amount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<Int?>(null) }
    var sending by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    BackHandler(onBack = onClose)

    val report = if (me == null || kind == null) null else {
        val chips = if (kind == Kind.NOTHING) 0 else amount.toLongOrNull()?.takeIf { it > 0 }
        chips?.let { HandReport(game.handNumber, me, kind == Kind.WON, it) }
    }

    fun submit(report: HandReport) {
        if (!game.accepts(report)) {
            error = R.string.report_refused
            return
        }
        error = null
        sending = true
        scope.launch {
            val result = send(report)
            sending = false
            when (result) {
                SendResult.SENT -> onClose()
                SendResult.REFUSED -> error = R.string.report_refused
                SendResult.UNREACHABLE -> error = R.string.report_unreachable
            }
        }
    }

    // The gradient is drawn by the app root: no background here.
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Column(
            Modifier.weight(1f).fadingVerticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ScreenTitle(stringResource(R.string.report_title), Modifier.padding(top = 26.dp))
            Text(stringResource(R.string.report_who), color = InkSoft, fontSize = 14.sp)
            Pills(game.activePlayers().map { it.id to it.name }, me, onPickMe)
            Text(stringResource(R.string.report_what), Modifier.padding(top = 8.dp), color = InkSoft, fontSize = 14.sp)
            Pills(Kind.entries.map { it to stringResource(it.label) }, kind) { kind = it }
            if (kind == Kind.WON || kind == Kind.PAID) {
                GlassTextField(
                    amount, { amount = digitsOnly(it) }, stringResource(R.string.report_amount),
                    Modifier.fillMaxWidth().testTag("report-amount"), KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = error == R.string.report_refused,
                )
                Text(
                    stringResource(if (kind == Kind.WON) R.string.hand_gain_hint else R.string.report_paid_hint),
                    color = InkSoft, fontSize = 14.sp,
                )
            }
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            ErrorLines(listOfNotNull(error))
            PrimaryButton(
                stringResource(R.string.report_send), { report?.let(::submit) },
                Modifier.fillMaxWidth().padding(top = 12.dp), enabled = report != null && !sending,
            )
            BackButton(onClose)
        }
    }
}

/** One choice among a few, wrapping on several lines. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Pills(choices: List<Pair<T, String>>, selected: T?, onSelect: (T) -> Unit) {
    FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.forEach { (value, label) ->
            val on = value == selected
            Text(
                label,
                Modifier.heightIn(min = 48.dp).clip(CircleShape).background(if (on) Ink else GlassFill)
                    .selectable(on, role = Role.RadioButton, onClick = { onSelect(value) })
                    .padding(horizontal = 16.dp).wrapContentHeight(),
                color = if (on) OnInk else Ink, fontSize = 16.sp,
            )
        }
    }
}
