package com.pokerassistant.ui.manage

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.pokerassistant.domain.GameError
import com.pokerassistant.domain.Settings
import com.pokerassistant.ui.theme.PokerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsScreenTest {
    @get:Rule val rule = createComposeRule()

    private val settings = Settings(startingStack = 1000)
    private val changes = mutableListOf<Settings>()
    private var backCalls = 0

    private fun show(errors: List<GameError> = emptyList()) {
        rule.setContent {
            PokerTheme { SettingsScreen(settings, onChange = { changes += it; errors }, onBack = { backCalls++ }) }
        }
    }

    private fun save() = rule.onNodeWithText("Enregistrer").performClick()

    @Test
    fun settingsScreenShowsStartingStackReadOnly() {
        show()
        rule.onNodeWithText("Tapis de départ : 1\u00A0000").assertExists()
        rule.onNodeWithTag("starting-stack").assertDoesNotExist()
    }

    @Test
    fun settingsChangeCallsOnChangeAndShowsReturnedErrors() {
        show(listOf(GameError.STARTING_STACK_LOCKED, GameError.LEVELS_EMPTY))
        rule.onNodeWithTag("hands-per-level").performScrollTo().performTextReplacement("5")
        rule.onNodeWithText("Suivi des jetons").performScrollTo().performClick()
        save()
        assertEquals(listOf(settings.copy(handsPerLevel = 5, chipTrackingEnabled = false)), changes)
        rule.onNodeWithText("Le tapis de départ ne peut plus être modifié.").assertExists()
        rule.onNodeWithText("Il faut au moins un niveau de blinds.").assertExists()
    }

    @Test
    fun localNumericErrorBlocksOnChange() {
        show()
        rule.onNodeWithTag("hands-per-level").performScrollTo().performTextReplacement("0")
        save()
        rule.onNodeWithText("Le nombre de mains par niveau doit être supérieur à 0.").assertExists()
        assertEquals(emptyList<Settings>(), changes)
    }

    @Test
    fun bigBlindStaysEditableWhenEscalationIsOff() {
        show()
        rule.onNodeWithText("Aucune").performScrollTo().performClick()
        rule.onNodeWithText("Mains par niveau").assertDoesNotExist()
        rule.onNodeWithTag("start-big-blind").performScrollTo().performTextReplacement("0")
        save()
        rule.onNodeWithText("La grosse blind de départ doit être supérieure à 0.").assertExists()
        assertEquals(emptyList<Settings>(), changes)
    }

    @Test
    fun savingFixedModeKeepsGameSettingsAndSetsTheIncrease() {
        show()
        rule.onNodeWithText("Fixe").performScrollTo().performClick()
        rule.onNodeWithTag("fixed-increment").performScrollTo().performTextReplacement("250")
        save()
        assertEquals(listOf(settings.copy(fixedIncrement = 250)), changes)
    }

    @Test
    fun backButtonCallsOnBack() {
        show()
        rule.onNodeWithText("Retour").performClick()
        assertEquals(1, backCalls)
    }
}
