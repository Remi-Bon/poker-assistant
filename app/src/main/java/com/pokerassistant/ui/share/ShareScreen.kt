package com.pokerassistant.ui.share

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.share.ShareInfo
import com.pokerassistant.ui.components.GlassButton
import com.pokerassistant.ui.components.GlassCard
import com.pokerassistant.ui.components.PrimaryButton
import com.pokerassistant.ui.components.ScreenTitle
import com.pokerassistant.ui.components.fadingVerticalScroll
import com.pokerassistant.ui.manage.BackButton
import com.pokerassistant.ui.manage.ErrorLines
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.InkSoft

/** Host side: starts or stops sharing, and shows what guests need. [onStart] returns false when there is no local network. */
@Composable
fun ShareScreen(info: ShareInfo?, onStart: () -> Boolean, onStop: () -> Unit, onJoinOther: () -> Unit, onBack: () -> Unit) {
    var noNetwork by remember { mutableStateOf(false) }

    // The gradient is drawn by the app root: no background here.
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Column(
            Modifier.weight(1f).fadingVerticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ScreenTitle(stringResource(R.string.share_title), Modifier.padding(top = 26.dp))
            if (info == null) {
                Text(stringResource(R.string.share_intro), color = InkSoft, fontSize = 16.sp)
            } else {
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.share_code_label), color = InkSoft, fontSize = 14.sp)
                        Text(info.code, color = Ink, fontSize = 64.sp, fontWeight = FontWeight.Light, letterSpacing = 0.15.em)
                    }
                }
                Text(stringResource(R.string.share_with_app), color = Ink, fontSize = 16.sp)
                Text(stringResource(R.string.share_with_browser), color = Ink, fontSize = 16.sp)
                Text("http://${info.address}", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.share_keep_open), color = InkSoft, fontSize = 14.sp)
            }
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            if (noNetwork) ErrorLines(listOf(R.string.share_no_network))
            if (info == null) {
                PrimaryButton(stringResource(R.string.share_start), { noNetwork = !onStart() }, Modifier.fillMaxWidth().padding(top = 12.dp))
                GlassButton(stringResource(R.string.share_join_other), onJoinOther, Modifier.fillMaxWidth().padding(top = 8.dp))
            } else {
                GlassButton(stringResource(R.string.share_stop), onStop, Modifier.fillMaxWidth().padding(top = 12.dp))
            }
            BackButton(onBack)
        }
    }
}
