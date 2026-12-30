package com.pokerassistant.ui.setup

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.pokerassistant.domain.BlindLevel
import com.pokerassistant.domain.BlindLevels
import com.pokerassistant.domain.GameError
import com.pokerassistant.domain.Settings
import com.pokerassistant.domain.levelAt
import com.pokerassistant.ui.theme.PokerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SetupScreenTest {
    @get:Rule val rule = createComposeRule()

    private var names: List<String>? = null
    private var settings: Settings? = null
    private var calls = 0

    private fun show(errors: List<GameError> = emptyList()) {
        rule.setContent {
            PokerTheme { SetupScreen(onOpenRules = { rulesOpened++ }) { n, s -> calls++; names = n; settings = s; errors } }
        }
    }

    private var rulesOpened = 0

    @Test
    fun rulesOnlyButtonOpensRulesWithoutStartingAGame() {
        show()
        rule.onNodeWithText("Juste voir les règles").performClick()
        assertEquals(1, rulesOpened)
        assertEquals(0, calls)
    }

    @Test
    fun privacyPolicyIsReadableInTheApp() {
        show()
        rule.onNodeWithText("Politique de confidentialité").performScrollTo().performClick()
        rule.onNodeWithText("ne collecte aucune donnée personnelle", substring = true).assertExists()
        rule.onNodeWithText("Fermer").performClick()
        rule.onNodeWithText("ne collecte aucune donnée personnelle", substring = true).assertDoesNotExist()
    }

    private fun name(i: Int, text: String) = rule.onNodeWithTag("name-$i").performScrollTo().performTextInput(text)

    private fun addPlayer() = rule.onNodeWithText("Ajouter un joueur").performScrollTo().performClick()

    private fun start() = rule.onNodeWithText("Commencer").performClick()

    private fun fill(a: String = "Léa", b: String = "Tom") {
        name(0, a)
        name(1, b)
    }

    @Test
    fun blankNamesAskThenBecomePlayerNumbersOnContinue() {
        show()
        name(0, "Léa")
        addPlayer()
        name(2, "   ")
        start()
        rule.onNodeWithText("Des noms sont vides").assertExists()
        rule.onNodeWithText("Ces joueurs", substring = true).assertExists()
        assertEquals(0, calls)
        rule.onNodeWithText("Continuer").performClick()
        assertEquals(listOf("Léa", "Joueur 2", "Joueur 3"), names)
    }

    @Test
    fun blankNamesDialogCanBeDismissedToEnterNames() {
        show()
        name(0, "Léa")
        start()
        rule.onNodeWithText("Saisir les noms").performClick()
        rule.onNodeWithText("Des noms sont vides").assertDoesNotExist()
        assertEquals(0, calls)
        name(1, "Tom")
        start()
        assertEquals(listOf("Léa", "Tom"), names)
    }

    @Test
    fun startButtonCallsOnStartWithTrimmedNamesInOrder() {
        show()
        fill("  Léa ", "Tom  ")
        addPlayer()
        name(2, "Sam")
        start()
        assertEquals(listOf("Léa", "Tom", "Sam"), names)
        assertEquals(Settings(), settings)
    }

    @Test
    fun errorsFromOnStartAreDisplayed() {
        show(listOf(GameError.NAME_DUPLICATE, GameError.NAME_BLANK, GameError.TOO_MANY_PLAYERS))
        fill()
        start()
        rule.onNodeWithText("Deux joueurs ont le même nom.").assertExists()
        rule.onNodeWithText("Un nom est vide.").assertExists()
        rule.onNodeWithText("Une partie compte 10 joueurs au maximum.").assertExists()
    }

    @Test
    fun addPlayerButtonDisabledAtTen() {
        show()
        repeat(8) { addPlayer() }
        rule.onNodeWithTag("name-9").assertExists()
        rule.onNodeWithText("Ajouter un joueur").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun removeDisabledAtTwoAndRemovesOtherwise() {
        show()
        rule.onNodeWithContentDescription("Supprimer Joueur 1").performScrollTo().assertIsNotEnabled()
        addPlayer()
        name(0, "A")
        name(1, "B")
        name(2, "C")
        rule.onNodeWithContentDescription("Supprimer Joueur 2").performScrollTo().assertIsEnabled().performClick()
        start()
        assertEquals(listOf("A", "C"), names)
    }

    @Test
    fun moveDownReordersNames() {
        show()
        fill("A", "B")
        rule.onNodeWithContentDescription("Descendre Joueur 1").performScrollTo().performClick()
        start()
        assertEquals(listOf("B", "A"), names)
    }

    @Test
    fun nameFieldIsLimitedToSixteenCharacters() {
        show()
        name(0, "x".repeat(20))
        name(1, "Tom")
        start()
        assertEquals("x".repeat(16), names!![0])
    }

    @Test
    fun handsPerLevelHiddenWhenEscalationOffButBigBlindStays() {
        show()
        rule.onNodeWithText("Mains par niveau").performScrollTo().assertExists()
        rule.onNodeWithText("Grosse blind de départ").assertExists()
        rule.onNodeWithText("Aucune").performScrollTo().performClick()
        rule.onNodeWithText("Mains par niveau").assertDoesNotExist()
        rule.onNodeWithText("Grosse blind de départ").assertExists()
        fill()
        start()
        assertEquals(false, settings!!.escalationEnabled)
        assertEquals(Settings().levels, settings!!.levels)
    }

    @Test
    fun modeSelectorShowsOnlyTheFieldsOfTheChosenMode() {
        show()
        rule.onNodeWithTag("blind-mode-auto").performScrollTo().assertIsSelected()
        rule.onNodeWithTag("hands-per-level").assertExists()
        rule.onNodeWithTag("fixed-increment").assertDoesNotExist()
        rule.onNodeWithText("Fixe").performClick()
        rule.onNodeWithTag("blind-mode-fixed").assertIsSelected()
        rule.onNodeWithTag("hands-per-level").assertExists()
        rule.onNodeWithTag("fixed-increment").performScrollTo().assertExists()
        rule.onNodeWithText("Aucune").performClick()
        rule.onNodeWithTag("hands-per-level").assertDoesNotExist()
        rule.onNodeWithTag("fixed-increment").assertDoesNotExist()
    }

    @Test
    fun fixedModePassesTheIncreaseAndFrequency() {
        show()
        fill()
        rule.onNodeWithText("Fixe").performScrollTo().performClick()
        rule.onNodeWithTag("fixed-increment").performScrollTo().performTextReplacement("500")
        rule.onNodeWithTag("hands-per-level").performScrollTo().performTextReplacement("4")
        start()
        assertEquals(Settings(handsPerLevel = 4, fixedIncrement = 500), settings)
        assertEquals(BlindLevel(260, 520), settings!!.levelAt(5))
    }

    @Test
    fun fixedModeWithoutIncreaseShowsErrorAndDoesNotStart() {
        show()
        fill()
        rule.onNodeWithText("Fixe").performScrollTo().performClick()
        rule.onNodeWithTag("fixed-increment").performScrollTo().performTextReplacement("0")
        start()
        rule.onNodeWithText("La hausse de la grosse blind doit être supérieure à 0.").assertExists()
        assertEquals(0, calls)
    }

    @Test
    fun fixedBlindGameStartsAtTheEnteredBigBlind() {
        show()
        fill()
        rule.onNodeWithText("Aucune").performScrollTo().performClick()
        rule.onNodeWithTag("start-big-blind").performScrollTo().performTextReplacement("50")
        start()
        assertEquals(50L, settings!!.levels.first().bigBlind)
        assertEquals(BlindLevel(25, 50), settings!!.levelAt(1))
        assertEquals(BlindLevel(25, 50), settings!!.levelAt(10_000))
    }

    @Test
    fun nonPositiveBigBlindWithEscalationOffShowsErrorAndDoesNotStart() {
        show()
        fill()
        rule.onNodeWithText("Aucune").performScrollTo().performClick()
        rule.onNodeWithTag("start-big-blind").performScrollTo().performTextReplacement("0")
        start()
        rule.onNodeWithText("La grosse blind de départ doit être supérieure à 0.").assertExists()
        assertEquals(0, calls)
    }

    @Test
    fun settingsPassedMatchTheForm() {
        show()
        fill()
        rule.onNodeWithTag("starting-stack").performScrollTo().performTextReplacement("500")
        rule.onNodeWithTag("hands-per-level").performScrollTo().performTextReplacement("5")
        rule.onNodeWithTag("start-big-blind").performScrollTo().performTextReplacement("40")
        rule.onNodeWithText("Suivi des jetons").performScrollTo().performClick()
        start()
        assertEquals(
            Settings(
                startingStack = 500, chipTrackingEnabled = false, escalationEnabled = true,
                handsPerLevel = 5, levels = BlindLevels.generate(40, 12),
            ),
            settings,
        )
    }

    @Test
    fun nonPositiveStackOrHandsPerLevelShowsError() {
        show()
        fill()
        rule.onNodeWithTag("starting-stack").performScrollTo().performTextReplacement("0")
        start()
        rule.onNodeWithText("Le tapis doit être supérieur à 0.").assertExists()
        rule.onNodeWithTag("starting-stack").performTextClearance()
        start()
        rule.onNodeWithText("Le tapis doit être supérieur à 0.").assertExists()
        rule.onNodeWithTag("starting-stack").performTextReplacement("1000")
        rule.onNodeWithTag("hands-per-level").performScrollTo().performTextReplacement("0")
        start()
        rule.onNodeWithText("Le nombre de mains par niveau doit être supérieur à 0.").assertExists()
        rule.onNodeWithTag("hands-per-level").performTextReplacement("8")
        rule.onNodeWithTag("start-big-blind").performScrollTo().performTextReplacement("0")
        start()
        rule.onNodeWithText("La grosse blind de départ doit être supérieure à 0.").assertExists()
        assertEquals(0, calls)
        assertNull(names)
    }

    @Test
    fun digitsOnlyAndCappedAtTwelve() {
        show()
        rule.onNodeWithTag("starting-stack").performScrollTo().performTextReplacement("1a2b3456789012345")
        fill()
        start()
        assertEquals(123456789012L, settings!!.startingStack)
    }
}
