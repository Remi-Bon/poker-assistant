package com.pokerassistant.ui.rules

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.pokerassistant.ui.components.CardFace
import com.pokerassistant.ui.components.Suit
import com.pokerassistant.ui.components.description
import com.pokerassistant.ui.theme.PokerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RulesTest {
    @get:Rule val rule = createComposeRule()

    private fun rankValue(rank: String) = when (rank) {
        "A" -> 14; "K" -> 13; "Q" -> 12; "J" -> 11
        else -> rank.toInt()
    }

    /** Name of the best poker hand in exactly 5 cards (A may be low in a straight). */
    private fun classify(cards: List<CardFace>): String {
        require(cards.size == 5)
        val values = cards.map { rankValue(it.rank) }.sorted()
        val flush = cards.map { it.suit }.distinct().size == 1
        val straight = values.distinct().size == 5 &&
            (values.last() - values.first() == 4 || values == listOf(2, 3, 4, 5, 14))
        val groups = values.groupingBy { it }.eachCount().values.sortedDescending()
        return when {
            straight && flush && values == listOf(10, 11, 12, 13, 14) -> "Quinte flush royale"
            straight && flush -> "Quinte flush"
            groups == listOf(4, 1) -> "Carré"
            groups == listOf(3, 2) -> "Full"
            flush -> "Couleur"
            straight -> "Quinte"
            groups == listOf(3, 1, 1) -> "Brelan"
            groups == listOf(2, 2, 1) -> "Double paire"
            groups == listOf(2, 1, 1, 1) -> "Paire"
            else -> "Carte haute"
        }
    }

    @Test
    fun classifyDistinguishesHands() {
        fun c(s: String) = s.split(" ").map { CardFace(it.dropLast(1), Suit.entries.first { s2 -> s2.symbol == it.takeLast(1) }) }
        assertEquals("Quinte", classify(c("A♠ 2♥ 3♦ 4♣ 5♠")))
        assertEquals("Carte haute", classify(c("K♠ A♥ 2♦ 3♣ 4♠")))
        assertEquals("Quinte flush", classify(c("A♠ 2♠ 3♠ 4♠ 5♠")))
        assertEquals("Couleur", classify(c("A♦ J♦ 8♦ 6♦ 3♦")))
    }

    @Test
    fun tabsAreInSpecOrder() {
        assertEquals(listOf("Mains", "Déroulé", "Relances", "Cas durs"), RulesTab.entries.map { it.label })
    }

    @Test
    fun handExamplesAreTenStrongestFirst() {
        assertEquals(10, handExamples.size)
        assertEquals("Quinte flush royale", handExamples.first().name)
        assertEquals("Carte haute", handExamples.last().name)
        handExamples.forEach {
            assertEquals(it.name, 5, it.cards.size)
            assertTrue(it.name, it.counted in 1..5)
            assertTrue(it.name, it.definition.isNotBlank())
        }
    }

    @Test
    fun everyExampleIsReallyThatHand() {
        handExamples.forEach { assertEquals(it.name, it.name, classify(it.cards)) }
        val counted = handExamples.associate { it.name to it.counted }
        assertEquals(
            mapOf(
                "Quinte flush royale" to 5, "Quinte flush" to 5, "Carré" to 4, "Full" to 5, "Couleur" to 5,
                "Quinte" to 5, "Brelan" to 3, "Double paire" to 4, "Paire" to 2, "Carte haute" to 1,
            ),
            counted,
        )
    }

    @Test
    fun handsTabShowsEveryHandNameAndItsCards() {
        rule.setContent { PokerTheme { RulesScreen(onBack = {}) } }
        handExamples.forEach { rule.onNodeWithText(it.name).performScrollTo().assertExists() }
        // Every card of every example is drawn (dimmed kickers included); faces repeat across hands, so count them.
        handExamples.flatMap { it.cards }.groupingBy { it.description() }.eachCount().forEach { (desc, n) ->
            rule.onAllNodesWithContentDescription(desc).assertCountEquals(n)
        }
        rule.onAllNodesWithContentDescription("As de pique").onFirst().assertExists()
        rule.onAllNodesWithContentDescription("10 de pique").onFirst().assertExists()
    }

    @Test
    fun tabsSwitchContent() {
        rule.setContent { PokerTheme { RulesScreen(onBack = {}) } }
        rule.onNodeWithText("Quinte flush royale").assertExists()
        rule.onNodeWithText("Déroulé").performClick()
        rule.onNodeWithTag("tab-deroule").assertExists()
        rule.onAllNodesWithText("Quinte flush royale").assertCountEquals(0)
    }

    @Test
    fun backButtonCallsOnBack() {
        var back = 0
        rule.setContent { PokerTheme { RulesScreen(onBack = { back++ }) } }
        rule.onNodeWithText("Retour").performClick()
        assertEquals(1, back)
    }
}
