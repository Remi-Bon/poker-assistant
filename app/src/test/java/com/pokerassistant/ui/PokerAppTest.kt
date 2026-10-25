package com.pokerassistant.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.pokerassistant.data.GameStore
import com.pokerassistant.domain.HandResult
import com.pokerassistant.domain.PlayerStatus
import com.pokerassistant.domain.Settings
import com.pokerassistant.domain.winner
import com.pokerassistant.ui.theme.PokerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PokerAppTest {
    @get:Rule val tmp = TemporaryFolder()
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val file by lazy { File(tmp.root, "game.json") }

    private fun viewModel() = GameViewModel(GameStore(file))

    private fun started(names: List<String> = listOf("Léa", "Tom", "Sam"), settings: Settings = Settings()) =
        viewModel().also { assertTrue(it.startNewGame(names, settings).isEmpty()) }

    private var ticks = 0

    private fun show(vm: GameViewModel) = rule.setContent { PokerTheme { PokerApp(vm, onHaptic = { ticks++ }) } }

    private fun pressBack() = rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }

    private fun assertOnGameScreen() = rule.onNodeWithText("Main suivante").assertExists()

    @Test
    fun startsOnSetupWhenNoSavedGame() {
        show(viewModel())
        rule.onNodeWithText("Commencer").assertExists()
        rule.onNodeWithText("Main suivante").assertDoesNotExist()
    }

    @Test
    fun startsOnGameScreenWhenSavedGameExists() {
        started()
        show(viewModel())
        assertOnGameScreen()
        rule.onNodeWithText("MAIN 1 · NIVEAU 1").assertExists()
    }

    @Test
    fun corruptSaveFileStartsOnSetup() {
        file.writeText("{ not json")
        show(viewModel())
        rule.onNodeWithText("Commencer").assertExists()
    }

    @Test
    fun startingAGameShowsGameScreenWithFirstPlayerAsDealer() {
        val vm = viewModel()
        show(vm)
        rule.onNodeWithTag("name-0").performScrollTo().performTextInput("Léa")
        rule.onNodeWithTag("name-1").performScrollTo().performTextInput("Tom")
        rule.onNodeWithText("Commencer").performClick()
        assertOnGameScreen()
        rule.onNodeWithText("MAIN 1 · NIVEAU 1").assertExists()
        rule.onNode(hasText("Léa") and hasContentDescription("Dealer")).assertExists()
        assertEquals(listOf("Léa", "Tom"), vm.game.value!!.players.map { it.name })
    }

    @Test
    fun nextHandWithTrackingOffAdvancesDirectly() {
        val vm = started(settings = Settings(chipTrackingEnabled = false))
        show(vm)
        rule.onNodeWithText("Main suivante").performClick()
        rule.onNodeWithText("MAIN 2 · NIVEAU 1").assertExists()
        rule.onNodeWithText("Qui a gagné ?").assertDoesNotExist()
        assertEquals(2, vm.game.value!!.handNumber)
        assertEquals(1, ticks)
    }

    @Test
    fun nextHandWithTrackingOnOpensHandResultScreen() {
        val vm = started()
        show(vm)
        rule.onNodeWithText("Main suivante").performClick()
        rule.onNodeWithText("Qui a gagné ?").assertExists()
        assertEquals(1, vm.game.value!!.handNumber)
        assertEquals(0, ticks)

        rule.onNodeWithText("Annuler").performClick()
        rule.onNodeWithText("MAIN 1 · NIVEAU 1").assertExists()
        assertEquals(0, ticks)

        rule.onNodeWithText("Main suivante").performClick()
        rule.onNodeWithText("Passer").performClick()
        rule.onNodeWithText("MAIN 2 · NIVEAU 1").assertExists()
        assertEquals(2, vm.game.value!!.handNumber)
        assertEquals(1, ticks)
    }

    @Test
    fun noTickWhenNoHandIsFinished() {
        val vm = started(settings = Settings(chipTrackingEnabled = false))
        show(vm)
        rule.runOnIdle {
            vm.setPlayerStatus(2, PlayerStatus.ABSENT)
            vm.setPlayerStatus(3, PlayerStatus.ABSENT)
        }
        rule.onNodeWithText("Main suivante").assertIsNotEnabled()
        assertEquals(0, ticks)
    }

    @Test
    fun undoAsksConfirmationAndOnlyConfirmUndoes() {
        val vm = started()
        show(vm)
        rule.runOnIdle { assertTrue(vm.finishHand(null).isEmpty()) }
        rule.onNodeWithText("MAIN 2 · NIVEAU 1").assertExists()

        rule.onNodeWithText("Annuler").performClick()
        rule.onNodeWithText("Annuler la dernière main ?").assertExists()
        assertEquals(2, vm.game.value!!.handNumber)

        rule.onNodeWithText("Garder").performClick()
        rule.onNodeWithText("Annuler la dernière main ?").assertDoesNotExist()
        assertEquals(2, vm.game.value!!.handNumber)

        rule.onNodeWithText("Annuler").performClick()
        rule.onNodeWithText("Annuler la dernière main").performClick()
        rule.onNodeWithText("MAIN 1 · NIVEAU 1").assertExists()
        assertEquals(1, vm.game.value!!.handNumber)
    }

    @Test
    fun gameOverScreenShowsWinnerAndUndoReopensGame() {
        val vm = started(names = listOf("Léa", "Tom"))
        show(vm)
        rule.runOnIdle { assertTrue(vm.finishHand(HandResult(mapOf(1L to 1000L), mapOf(2L to 1000L))).isEmpty()) }
        rule.onNodeWithText("Vainqueur").assertExists()
        rule.onNodeWithText("Léa").assertExists()
        rule.onNodeWithText("Main suivante").assertDoesNotExist()

        rule.onNodeWithText("Annuler la dernière main").performClick()
        rule.onNodeWithText("Annuler la dernière main ?").assertExists()
        assertNotNull(vm.game.value!!.winner)
        rule.onNode(hasText("Annuler la dernière main") and hasAnyAncestor(isDialog())).performClick()
        assertOnGameScreen()
        rule.onNodeWithText("MAIN 1 · NIVEAU 1").assertExists()
    }

    @Test
    fun newGameAsksConfirmationBeforeReplacing() {
        val vm = started()
        show(vm)
        rule.onNodeWithText("Réglages").performClick()
        rule.onNodeWithText("Nouvelle partie").performClick()
        rule.onNodeWithText("Remplacer la partie en cours ?").assertExists()

        rule.onNodeWithText("Garder").performClick()
        rule.onNodeWithText("Remplacer la partie en cours ?").assertDoesNotExist()
        assertNotNull(vm.game.value)

        rule.onNodeWithText("Nouvelle partie").performClick()
        rule.onNodeWithText("Remplacer").performClick()
        rule.onNodeWithText("Commencer").assertExists()
        assertNull(vm.game.value)
        assertNull(GameStore(file).load())
    }

    @Test
    fun rulesAndPlayersOpenFromGameScreenAndBackReturns() {
        show(started())
        rule.onNodeWithText("Règles").performClick()
        rule.onNodeWithText("Main suivante").assertDoesNotExist()
        pressBack()
        assertOnGameScreen()

        rule.onNodeWithText("Joueurs").performClick()
        rule.onNodeWithText("Nouveau joueur").assertExists()
        pressBack()
        assertOnGameScreen()
    }

    @Test
    fun hintShownWhenFewerThanTwoPlayersPresent() {
        val vm = started()
        show(vm)
        rule.onNodeWithText("Il faut au moins 2 joueurs présents").assertDoesNotExist()
        rule.runOnIdle {
            vm.setPlayerStatus(2, PlayerStatus.ABSENT)
            vm.setPlayerStatus(3, PlayerStatus.ABSENT)
        }
        rule.onNodeWithText("Il faut au moins 2 joueurs présents").assertExists()
        rule.onNodeWithText("Main suivante").assertIsNotEnabled()
    }
}
