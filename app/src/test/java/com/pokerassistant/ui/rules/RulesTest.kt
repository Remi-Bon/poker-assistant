package com.pokerassistant.ui.rules

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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

    private val titles = listOf("Classement des mains", "Déroulement d'une main", "Relances et all-in", "Cas difficiles")

    @Test
    fun sectionsAreInSpecOrder() {
        assertEquals(titles, rulesSections.map { it.title })
    }

    @Test
    fun handRankingHasTenEntriesStrongestFirst() {
        val lines = rulesSections.first().lines
        assertEquals(10, lines.size)
        assertTrue(lines.first().contains("Quinte flush royale"))
        assertTrue(lines.last().contains("Carte haute"))
    }

    @Test
    fun everySectionHasNonBlankLines() {
        rulesSections.forEach { section ->
            assertTrue(section.title, section.lines.isNotEmpty())
            assertTrue(section.title, section.lines.none { it.isBlank() })
        }
    }

    @Test
    fun screenShowsEverySectionTitleAndIsScrollable() {
        rule.setContent { PokerTheme { RulesScreen(onBack = {}) } }
        titles.forEach { rule.onNodeWithText(it).performScrollTo().assertExists() }
    }

    @Test
    fun backButtonCallsOnBack() {
        var back = 0
        rule.setContent { PokerTheme { RulesScreen(onBack = { back++ }) } }
        rule.onNodeWithText("Retour").performClick()
        assertEquals(1, back)
    }
}
