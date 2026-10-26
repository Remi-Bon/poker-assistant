package com.pokerassistant.ui.game

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.pokerassistant.domain.Player
import com.pokerassistant.ui.theme.PokerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GameOverScreenTest {
    @get:Rule val rule = createComposeRule()

    private var undos = 0
    private var newGames = 0

    private fun show() {
        rule.setContent {
            PokerTheme { GameOverScreen(Player(1, "Léa", 3000), onUndo = { undos++ }, onNewGame = { newGames++ }) }
        }
    }

    @Test
    fun showsTheWinnerNameAndCaption() {
        show()
        rule.onNodeWithText("Léa").assertExists()
        rule.onNodeWithText("VAINQUEUR").assertExists()
    }

    @Test
    fun newGameCallsOnNewGame() {
        show()
        rule.onNodeWithText("Nouvelle partie").performClick()
        assertEquals(1, newGames)
        assertEquals(0, undos)
    }

    @Test
    fun undoCallsOnUndo() {
        show()
        rule.onNodeWithText("Annuler la dernière main").performClick()
        assertEquals(1, undos)
        assertEquals(0, newGames)
    }
}
