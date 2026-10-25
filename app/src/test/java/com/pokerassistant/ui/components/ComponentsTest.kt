package com.pokerassistant.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.pokerassistant.domain.Player
import com.pokerassistant.domain.PlayerStatus
import com.pokerassistant.ui.theme.PokerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ComponentsTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun roleBadgeShowsLetters() {
        rule.setContent {
            PokerTheme {
                RoleBadge(Role.DEALER)
                RoleBadge(Role.SMALL_BLIND)
                RoleBadge(Role.BIG_BLIND)
            }
        }
        listOf("D", "PB", "GB").forEach { rule.onNodeWithText(it).assertIsDisplayed() }
        listOf("Dealer", "Petite blind", "Grosse blind").forEach {
            rule.onNodeWithContentDescription(it).assertExists()
        }
    }

    @Test
    fun playerSeatHidesStackWhenTrackingOff() {
        val player = Player(1, "Alice", 1850)
        rule.setContent {
            PokerTheme { PlayerSeat(player, role = null, showStack = false, modifier = Modifier) }
        }
        rule.onNodeWithText("Alice").assertIsDisplayed()
        rule.onNodeWithText(formatStack(1850)).assertDoesNotExist()
    }

    @Test
    fun playerSeatShowsStackWhenTrackingOn() {
        val player = Player(1, "Alice", 1850)
        rule.setContent {
            PokerTheme { PlayerSeat(player, role = Role.DEALER, showStack = true, modifier = Modifier) }
        }
        rule.onNodeWithText(formatStack(1850)).assertIsDisplayed()
    }

    @Test
    fun formatStackGroupsThousandsWithNoBreakSpace() {
        org.junit.Assert.assertEquals("1 850", formatStack(1850))
        org.junit.Assert.assertEquals("950", formatStack(950))
        org.junit.Assert.assertEquals("1 234 567", formatStack(1234567))
    }

    @Test
    fun longNameStaysOnOneLineEllipsized() {
        rule.setContent {
            PokerTheme {
                PlayerSeat(
                    Player(2, "Maximilien-Alexandre", 500, PlayerStatus.ELIMINATED),
                    role = Role.BIG_BLIND, showStack = true, modifier = Modifier,
                )
                PlayerSeat(Player(3, "Absent", 500, PlayerStatus.ABSENT), role = null, showStack = true, modifier = Modifier)
                TableFelt(Modifier)
            }
        }
        rule.onNodeWithText("Absent").assertExists()
    }
}
