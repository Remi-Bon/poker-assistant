package com.pokerassistant.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import com.pokerassistant.domain.Player
import com.pokerassistant.ui.theme.PokerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ComponentsTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun roleBadgeIsOneAccessibilityNodeNamedAfterItsRole() {
        rule.setContent {
            PokerTheme {
                Column {
                    RoleBadge(Role.DEALER)
                    RoleBadge(Role.SMALL_BLIND)
                    RoleBadge(Role.BIG_BLIND)
                }
            }
        }
        listOf("Dealer", "Petite blind", "Grosse blind").forEach {
            rule.onNodeWithContentDescription(it).assertIsDisplayed()
        }
        // In the merged tree TalkBack reads, the letter is not a second node: no "Dealer" then "D".
        listOf("D", "PB", "GB").forEach { rule.onNodeWithText(it).assertDoesNotExist() }
    }

    @Test
    fun playerSeatHidesStackWhenTrackingOff() {
        val player = Player(1, "Alice", 1850)
        rule.setContent {
            PokerTheme { PlayerSeat(player, roles = emptyList(), showStack = false, modifier = Modifier) }
        }
        rule.onNodeWithText("Alice").assertIsDisplayed()
        rule.onNodeWithText(formatStack(1850), useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun playerSeatShowsStackWhenTrackingOn() {
        val player = Player(1, "Alice", 1850)
        rule.setContent {
            PokerTheme { PlayerSeat(player, roles = listOf(Role.DEALER), showStack = true, modifier = Modifier) }
        }
        rule.onNodeWithText(formatStack(1850), useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun playerSeatCarriesSeveralBadges() {
        rule.setContent {
            PokerTheme {
                PlayerSeat(Player(1, "Alice", 1850), roles = listOf(Role.DEALER, Role.SMALL_BLIND), showStack = true)
            }
        }
        rule.onNode(hasText("Alice") and hasContentDescription("Dealer") and hasContentDescription("Petite blind"))
            .assertIsDisplayed()
    }

    @Test
    fun formatStackGroupsThousandsWithNoBreakSpace() {
        assertEquals('\u00A0', formatStack(1850)[1])
        assertEquals("1\u00A0850", formatStack(1850))
        assertEquals("950", formatStack(950))
        assertEquals("1\u00A0234\u00A0567", formatStack(1234567))
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE) // legacy graphics measures text at ~0 width, so nothing would overflow
    fun sixteenCharacterNameStaysOnOneLineEllipsized() {
        val name = "Marie-Antoinette"
        assertEquals(16, name.length)
        rule.setContent {
            PokerTheme { PlayerSeat(Player(2, name, 500), roles = emptyList(), showStack = true) }
        }
        val node = rule.onNodeWithText(name, useUnmergedTree = true)
        node.assertIsDisplayed()
        val layouts = mutableListOf<TextLayoutResult>()
        node.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts)
        assertEquals(1, layouts.single().lineCount)
        assertTrue(layouts.single().isLineEllipsized(0))
    }
}
