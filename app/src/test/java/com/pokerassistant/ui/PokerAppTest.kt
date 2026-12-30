package com.pokerassistant.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.pokerassistant.data.GameStore
import com.pokerassistant.data.SavedSetup
import com.pokerassistant.data.SetupStore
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
        rule.onNode(hasText("Léa") and hasText("DEALER · PETITE BLIND")).assertExists()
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
        rule.onNodeWithText("Sans résultat").performClick()
        rule.onNodeWithText("Terminer la main").performClick()
        rule.onNodeWithText("MAIN 2 · NIVEAU 1").assertExists()
        assertEquals(2, vm.game.value!!.handNumber)
        assertEquals(1, ticks)
    }

    @Test
    fun typedNamesSurviveAVisitToTheRules() {
        show(viewModel())
        rule.onNodeWithTag("name-0").performScrollTo().performTextInput("Léa")
        rule.onNodeWithText("Juste voir les règles").performClick()
        rule.onNodeWithText("Retour").performClick()
        rule.onNodeWithTag("name-0").assertTextContains("Léa")
    }

    @Test
    fun newGameStartsFromThePreviousPlayersAndSettings() {
        val vm = started(settings = Settings(startingStack = 2500, handsPerLevel = 5))
        show(vm)
        rule.onNodeWithText("Réglages").performClick()
        rule.onNodeWithText("Nouvelle partie").performClick()
        rule.onNodeWithText("Remplacer").performClick()
        listOf("Léa", "Tom", "Sam").forEachIndexed { i, n -> rule.onNodeWithTag("name-$i").assertTextContains(n) }
        rule.onNodeWithText("Commencer").performClick()
        val game = vm.game.value!!
        assertEquals(listOf("Léa", "Tom", "Sam"), game.players.map { it.name })
        assertEquals(2500L, game.settings.startingStack)
        assertEquals(5, game.settings.handsPerLevel)
    }

    @Test
    fun systemBackOnPayersReturnsToWinners() {
        show(started())
        rule.onNodeWithText("Main suivante").performClick()
        rule.onNodeWithText("Léa").performClick()
        rule.onNodeWithTag("gain-1").performTextInput("200")
        rule.onNodeWithText("Suivant").performClick()
        rule.onNodeWithText("Qui a payé ?").assertExists()
        pressBack()
        rule.onNodeWithText("Qui a gagné ?").assertExists()
        rule.onNodeWithTag("gain-1").assertTextContains("200")
        pressBack()
        assertOnGameScreen()
    }

    @Test
    fun rebuyFromTheGameOverScreenReopensTheGame() {
        val vm = started(names = listOf("Léa", "Tom"))
        show(vm)
        rule.runOnIdle { vm.finishHand(HandResult(mapOf(1L to 1000L), mapOf(2L to 1000L))) }
        rule.onNodeWithText("Joueurs").performClick()
        rule.onNodeWithText("Recave").performScrollTo().performClick()
        rule.onNodeWithText("Enregistrer").performClick()
        rule.onNodeWithText("Retour").performClick()
        rule.onNodeWithText("MAIN 2 · NIVEAU 1").assertExists()
    }

    @Test
    fun chipCaseFillsTheSettingsAndIsRemembered() {
        val vm = viewModel()
        show(vm)
        rule.onNodeWithText("Calculer la cave avec ma mallette").performScrollTo().performClick()
        rule.onNodeWithText("Pas assez de jetons pour 2 joueurs.").assertExists()
        rule.onNodeWithText("Utiliser ces réglages").assertIsNotEnabled()
        listOf(5, 25, 100).forEach { rule.onNodeWithTag("chips-$it").performScrollTo().performTextInput("100") }
        rule.onNodeWithText("Tapis de départ : 1\u00A0000").assertExists()
        rule.onNodeWithText("Utiliser ces réglages").performClick()
        rule.onNodeWithTag("starting-stack").assertTextContains("1000")
        rule.onNodeWithTag("start-big-blind").assertTextContains("10")
        rule.onNodeWithTag("fixed-increment").assertTextContains("10")
        rule.onNodeWithText("Calculer la cave avec ma mallette").performScrollTo().performClick()
        rule.onNodeWithTag("chips-25").assertTextContains("100")
        pressBack()
        rule.onNodeWithText("Commencer").assertExists()
    }

    @Test
    fun typedNamesAndSettingsAreSavedAtOnce() {
        show(viewModel())
        rule.onNodeWithTag("name-0").performScrollTo().performTextInput("Léa")
        rule.onNodeWithText("Suivi des jetons").performScrollTo().performClick()
        rule.waitForIdle()
        val saved = SetupStore(rule.activity).load()!!
        assertEquals(listOf("Léa", ""), saved.names)
        assertEquals(false, saved.settings.chipTrackingEnabled)
    }

    @Test
    fun reopenedAppShowsTheSavedNamesAndSettings() {
        SetupStore(rule.activity).save(SavedSetup(listOf("Léa", "Tom", "Sam"), Settings(startingStack = 2500)))
        show(viewModel())
        listOf("Léa", "Tom", "Sam").forEachIndexed { i, n -> rule.onNodeWithTag("name-$i").assertTextContains(n) }
        rule.onNodeWithTag("starting-stack").assertTextContains("2500")
    }

    @Test
    fun postedBlindsAreAlreadyCountedAsPaid() {
        val vm = started() // Léa deals, Tom small blind 10, Sam big blind 20
        show(vm)
        rule.onNodeWithText("Main suivante").performClick()
        rule.onNodeWithText("Léa").performClick()
        rule.onNodeWithTag("gain-1").performTextInput("30")
        rule.onNodeWithText("Suivant").performClick()
        rule.onNodeWithTag("share-2").assertTextContains("10")
        rule.onNodeWithTag("share-3").assertTextContains("20")
        rule.onNodeWithText("Valider").performClick()
        assertEquals(listOf(1030L, 990L, 980L), vm.game.value!!.players.map { it.stack })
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
        rule.onNodeWithText("VAINQUEUR").assertExists()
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
