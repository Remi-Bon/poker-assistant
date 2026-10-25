package com.pokerassistant.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.domain.Player
import com.pokerassistant.ui.theme.Background
import com.pokerassistant.ui.theme.TextMuted
import com.pokerassistant.ui.theme.TextPrimary

/** Shown instead of the game screen once a single player is left. */
@Composable
fun GameOverScreen(winner: Player, onUndo: () -> Unit, onNewGame: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Background).safeDrawingPadding().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(R.string.game_over_eyebrow),
                color = TextMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.14.em,
            )
            Text(
                winner.name,
                modifier = Modifier.padding(top = 6.dp),
                color = TextPrimary, fontSize = 48.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.02).em,
                textAlign = TextAlign.Center,
            )
        }
        Button(
            onNewGame,
            Modifier.fillMaxWidth().heightIn(min = 54.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = TextPrimary, contentColor = Background),
        ) { Text(stringResource(R.string.new_game), fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
        TextButton(
            onUndo,
            Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 22.dp).heightIn(min = 48.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = TextMuted),
        ) { Text(stringResource(R.string.game_over_undo), fontSize = 15.sp, fontWeight = FontWeight.Medium) }
    }
}
