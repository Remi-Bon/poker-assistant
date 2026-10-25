package com.pokerassistant.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokerassistant.domain.Player
import com.pokerassistant.domain.PlayerStatus
import com.pokerassistant.ui.theme.Avatar
import com.pokerassistant.ui.theme.AvatarBorder
import com.pokerassistant.ui.theme.AvatarBorderRole
import com.pokerassistant.ui.theme.TextMuted
import com.pokerassistant.ui.theme.TextPrimary

/** 1850 -> "1 850" with U+00A0 so a stack never wraps. */
fun formatStack(value: Long): String =
    value.toString().reversed().chunked(3).joinToString(" ").reversed()

@Composable
fun PlayerSeat(player: Player, role: Role?, showStack: Boolean, modifier: Modifier = Modifier) {
    val dimmed = player.status != PlayerStatus.ACTIVE
    Column(
        modifier.width(76.dp).alpha(if (dimmed) 0.45f else 1f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            Box(
                Modifier.size(46.dp)
                    .background(Avatar, CircleShape)
                    .border(1.dp, if (role != null) AvatarBorderRole else AvatarBorder, CircleShape),
                Alignment.Center,
            ) {
                Text(
                    player.name.firstOrNull()?.uppercase() ?: "",
                    color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                )
            }
            if (role != null) Box(Modifier.align(Alignment.BottomEnd).offset(9.dp, 5.dp)) { RoleBadge(role) }
        }
        Text(
            player.name,
            modifier = Modifier.padding(top = 4.dp),
            color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            textDecoration = if (player.status == PlayerStatus.ELIMINATED) TextDecoration.LineThrough else null,
        )
        if (showStack) Text(formatStack(player.stack), color = TextMuted, fontSize = 11.sp, maxLines = 1)
    }
}
