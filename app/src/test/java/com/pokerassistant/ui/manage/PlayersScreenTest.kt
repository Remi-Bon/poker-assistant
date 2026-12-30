package com.pokerassistant.ui.manage

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.pokerassistant.domain.Game
import com.pokerassistant.domain.GameError
import com.pokerassistant.domain.Player
import com.pokerassistant.domain.PlayerStatus
import com.pokerassistant.domain.Roles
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
class PlayersScreenTest {
    @get:Rule val rule = createComposeRule()

    private val game = Game(
        players = listOf(
            Player(1, "Léa", 1500),
            Player(2, "Tom", 1000),
            Player(3, "Sam", 800, PlayerStatus.ABSENT),
            Player(4, "Bob", 0, PlayerStatus.ELIMINATED),
        ),
        settings = Settings(startingStack = 1000),
        handNumber = 3,
        roles = Roles(1, 2, 3),
        nextPlayerId = 5,
    )

    private val statusCalls = mutableListOf<Pair<Long, PlayerStatus>>()
    private val moveCalls = mutableListOf<Pair<Long, Int>>()
    private val addCalls = mutableListOf<Triple<String, Long, Long>>()
    private val stackCalls = mutableListOf<Pair<Long, Long>>()
    private var backCalls = 0

    private fun show(addErrors: List<GameError> = emptyList(), game: Game = this.game) {
        rule.setContent {
            PokerTheme {
                PlayersScreen(
                    game,
                    onAdd = { n, after, stack -> addCalls += Triple(n, after, stack); addErrors },
                    onSetStatus = { id, s -> statusCalls += id to s; emptyList() },
                    onSetStack = { id, s -> stackCalls += id to s; emptyList() },
                    onMove = { id, i -> moveCalls += id to i; emptyList() },
                    onBack = { backCalls++ },
                )
            }
        }
    }

    @Test
    fun listsPlayersWithStackAndStatusAndShowsBanner() {
        show()
        rule.onNodeWithText("1\u00A0500").assertExists()
        rule.onNodeWithText("800 · absent").assertExists()
        rule.onNodeWithText("0 · éliminé").assertExists()
        rule.onNodeWithText("Les changements comptent à partir de la main suivante.").assertExists()
    }

    @Test
    fun playerRowsHideTheAvatarInitialFromAccessibility() {
        show()
        // One accessibility node per player (name, stack): the decorative initial is not read next to the name.
        rule.onNode(hasText("Léa") and hasText("1\u00A0500")).assertExists()
        listOf("L", "T", "S", "B").forEach { rule.onNodeWithText(it).assertDoesNotExist() }
    }

    @Test
    fun absentPlayerKeepsItsToggleAndIsDimmed() {
        show()
        rule.onNodeWithContentDescription("Marquer Sam présent").performScrollTo().assertIsEnabled().performClick()
        assertEquals(listOf(3L to PlayerStatus.ACTIVE), statusCalls)
        rule.onNodeWithText("800 · absent").assertExists()
    }

    @Test
    fun toggleAbsentCallsOnSetStatus() {
        show()
        rule.onNodeWithContentDescription("Marquer Léa absent").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Marquer Sam présent").performScrollTo().performClick()
        assertEquals(listOf(1L to PlayerStatus.ABSENT, 3L to PlayerStatus.ACTIVE), statusCalls)
    }

    @Test
    fun eliminatedPlayerHasNoToggle() {
        show()
        rule.onNodeWithContentDescription("Marquer Bob absent").assertDoesNotExist()
        rule.onNodeWithContentDescription("Marquer Bob présent").assertDoesNotExist()
    }

    @Test
    fun stackCanBeCorrectedAndEliminatedPlayerCanRebuy() {
        show()
        rule.onNodeWithContentDescription("Modifier le tapis de Léa").performScrollTo().performClick()
        rule.onNodeWithTag("edit-stack").assertTextContains("1500")
        rule.onNodeWithTag("edit-stack").performTextReplacement("0")
        rule.onNodeWithText("Enregistrer").assertIsNotEnabled()
        rule.onNodeWithTag("edit-stack").performTextReplacement("1700")
        rule.onNodeWithText("Enregistrer").performClick()
        rule.onNodeWithContentDescription("Recave de Bob").performScrollTo().performClick()
        rule.onNodeWithText("Enregistrer").performClick()
        assertEquals(listOf(1L to 1700L, 4L to 1000L), stackCalls)
        rule.onNodeWithContentDescription("Éliminer Léa").assertDoesNotExist()
    }

    @Test
    fun withoutChipTrackingPlayersAreEliminatedAndReinstatedByHand() {
        show(game = game.copy(settings = game.settings.copy(chipTrackingEnabled = false)))
        rule.onNodeWithContentDescription("Éliminer Léa").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Réintégrer Bob").performScrollTo().performClick()
        assertEquals(listOf(1L to PlayerStatus.ELIMINATED, 4L to PlayerStatus.ACTIVE), statusCalls)
        rule.onNodeWithContentDescription("Modifier le tapis de Léa").assertDoesNotExist()
    }

    @Test
    fun addPlayerFormPassesNameAfterIdAndStack() {
        show()
        rule.onNodeWithTag("add-stack").performScrollTo().assertTextContains("1000")
        rule.onNodeWithTag("add-name").performScrollTo().performTextInput("  Zoé ")
        rule.onNodeWithTag("add-stack").performTextReplacement("5a00")
        rule.onNodeWithText("Ajouter").performScrollTo()
        rule.onNodeWithTag("after-2").performClick()
        rule.onNodeWithText("Ajouter").performClick()
        assertEquals(listOf(Triple("Zoé", 2L, 500L)), addCalls)
    }

    @Test
    fun addDefaultsToSittingAfterTheLastPlayer() {
        show()
        rule.onNodeWithTag("add-name").performScrollTo().performTextInput("Zoé")
        rule.onNodeWithText("Ajouter").performScrollTo().performClick()
        assertEquals(listOf(Triple("Zoé", 4L, 1000L)), addCalls)
    }

    @Test
    fun nameFieldIsLimitedToSixteenCharacters() {
        show()
        rule.onNodeWithTag("add-name").performScrollTo().performTextInput("x".repeat(20))
        rule.onNodeWithText("Ajouter").performScrollTo().performClick()
        assertEquals("x".repeat(16), addCalls.single().first)
    }

    @Test
    fun addErrorsShown() {
        show(listOf(GameError.NAME_DUPLICATE, GameError.TOO_MANY_PLAYERS))
        rule.onNodeWithTag("add-name").performScrollTo().performTextInput("Léa")
        rule.onNodeWithText("Ajouter").performScrollTo().performClick()
        rule.onNodeWithText("Deux joueurs ont le même nom.").assertExists()
        rule.onNodeWithText("Une partie compte 10 joueurs au maximum.").assertExists()
    }

    @Test
    fun moveUpAndDownCallOnMoveWithNewIndex() {
        show()
        rule.onNodeWithContentDescription("Descendre Léa").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Monter Tom").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Monter Sam").performScrollTo().performClick()
        assertEquals(listOf(1L to 1, 2L to 0, 3L to 1), moveCalls)
    }

    @Test
    fun firstPlayerCannotMoveUpNorLastDown() {
        show()
        rule.onNodeWithContentDescription("Monter Léa").performScrollTo().assertIsNotEnabled()
        rule.onNodeWithContentDescription("Descendre Léa").assertIsEnabled()
        rule.onNodeWithContentDescription("Descendre Bob").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun backButtonCallsOnBack() {
        show()
        rule.onNodeWithText("Retour").performClick()
        assertEquals(1, backCalls)
    }
}
