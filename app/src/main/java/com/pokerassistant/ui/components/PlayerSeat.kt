package com.pokerassistant.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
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
    value.toString().reversed().chunked(3).joinToString("\u00A0").reversed()

/** One accessibility node per seat: TalkBack reads the roles, the name and the stack together. */
@Composable
fun PlayerSeat(player: Player, roles: List<Role>, showStack: Boolean, modifier: Modifier = Modifier) {
    val dimmed = player.status != PlayerStatus.ACTIVE
    Column(
        modifier.width(76.dp).alpha(if (dimmed) 0.45f else 1f).semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(46.dp)) {
            Box(
                Modifier.matchParentSize()
                    .background(Avatar, CircleShape)
                    .border(1.dp, if (roles.isNotEmpty()) AvatarBorderRole else AvatarBorder, CircleShape),
                Alignment.Center,
            ) {
                Text(
                    player.name.firstOrNull()?.uppercase() ?: "",
                    modifier = Modifier.clearAndSetSemantics {},
                    color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                )
            }
            if (roles.isNotEmpty()) {
                // Unbounded so several badges (heads-up dealer is also small blind) grow leftwards without
                // widening the seat; they overlap a little, like stacked chips.
                Row(
                    Modifier.align(Alignment.BottomEnd).offset(9.dp, 5.dp)
                        .wrapContentSize(Alignment.BottomEnd, unbounded = true),
                    horizontalArrangement = Arrangement.spacedBy((-5).dp),
                ) { roles.forEach { RoleBadge(it) } }
            }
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
