package com.pokerassistant.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokerassistant.R
import com.pokerassistant.ui.theme.Background
import com.pokerassistant.ui.theme.BigBlindColor
import com.pokerassistant.ui.theme.DealerColor
import com.pokerassistant.ui.theme.SmallBlindColor

enum class Role { DEALER, SMALL_BLIND, BIG_BLIND }

@Composable
fun RoleBadge(role: Role) {
    val (letter, description, color) = when (role) {
        Role.DEALER -> Triple(R.string.role_dealer_letter, R.string.role_dealer_description, DealerColor)
        Role.SMALL_BLIND -> Triple(R.string.role_small_blind_letter, R.string.role_small_blind_description, SmallBlindColor)
        Role.BIG_BLIND -> Triple(R.string.role_big_blind_letter, R.string.role_big_blind_description, BigBlindColor)
    }
    val desc = stringResource(description)
    Surface(
        modifier = Modifier.clearAndSetSemantics { contentDescription = desc },
        shape = RoundedCornerShape(11.dp),
        color = color,
        border = BorderStroke(2.dp, Background),
    ) {
        Box(Modifier.defaultMinSize(minWidth = 22.dp, minHeight = 22.dp).padding(horizontal = 6.dp), Alignment.Center) {
            Text(stringResource(letter), color = Background, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}
