package com.pokerassistant.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.pokerassistant.domain.Player
import com.pokerassistant.ui.theme.PokerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DrawnComponentsTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun chipCountGrowsWithLevelAndIsCapped() {
        assertEquals(4, chipCount(0))
        assertEquals(6, chipCount(2))
        assertEquals(9, chipCount(4))
        assertEquals(12, chipCount(6))
        assertEquals(12, chipCount(40))
        assertEquals(3, chipCount(-5))
    }

    @Test
    fun dimmedAvatarColorIsOpaqueAndLighter() {
        (1L..10L).map(::playerColor).forEach {
            val d = dimmedColor(it)
            assertEquals(1f, d.alpha, 0f)
            assertTrue(d.red >= it.red && d.green >= it.green && d.blue >= it.blue && d != it)
        }
    }

    @Test
    fun playerColorsAreTenDistinctValuesThatWrap() {
        assertEquals(10, (1L..10L).map(::playerColor).toSet().size)
        assertEquals(playerColor(1), playerColor(11))
        assertEquals(Color(0xFFFFB3C1), playerColor(1))
    }

    @Test
    fun cardDescriptionsAreFrench() {
        val res = RuntimeEnvironment.getApplication().resources
        assertEquals("As de pique", CardFace("A", Suit.SPADES).description(res))
        assertEquals("10 de cœur", CardFace("10", Suit.HEARTS).description(res))
        assertEquals("Dame de carreau", CardFace("Q", Suit.DIAMONDS).description(res))
        assertEquals("Valet de trèfle", CardFace("J", Suit.CLUBS).description(res))
        assertEquals("Roi de pique", CardFace("K", Suit.SPADES).description(res))
    }

    @Test
    @Config(sdk = [34], qualifiers = "en")
    fun cardDescriptionsAreEnglishInEnglish() {
        val res = RuntimeEnvironment.getApplication().resources
        assertEquals("Ace of spades", CardFace("A", Suit.SPADES).description(res))
        assertEquals("10 of hearts", CardFace("10", Suit.HEARTS).description(res))
        assertEquals("Queen of diamonds", CardFace("Q", Suit.DIAMONDS).description(res))
        assertEquals("Jack of clubs", CardFace("J", Suit.CLUBS).description(res))
        assertEquals("King of spades", CardFace("K", Suit.SPADES).description(res))
    }

    @Test
    fun playingCardExposesItsDescription() {
        rule.setContent {
            PokerTheme {
                PlayingCard(CardFace("K", Suit.HEARTS))
                PlayingCard(null)
            }
        }
        rule.onNodeWithContentDescription("Roi de cœur").assertIsDisplayed()
        rule.onNodeWithContentDescription("Carte face cachée").assertIsDisplayed()
    }

    @Test
    fun playerAvatarShowsTheUppercaseInitial() {
        rule.setContent { PokerTheme { PlayerAvatar(Player(1, "léa", 100)) } }
        rule.onNodeWithText("L", useUnmergedTree = true).assertIsDisplayed()
    }
}
