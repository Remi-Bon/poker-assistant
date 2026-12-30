package com.pokerassistant.ui.game

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.github.takahirom.roborazzi.captureRoboImage
import com.pokerassistant.data.ChipCaseStore
import com.pokerassistant.domain.Game
import com.pokerassistant.domain.HandResult
import com.pokerassistant.domain.Outcome
import com.pokerassistant.domain.Settings
import com.pokerassistant.domain.finishHand
import com.pokerassistant.domain.newGame
import com.pokerassistant.domain.summary
import com.pokerassistant.domain.togglePause
import com.pokerassistant.domain.winner
import com.pokerassistant.ui.manage.PlayersScreen
import com.pokerassistant.ui.setup.ChipsScreen
import com.pokerassistant.ui.setup.SettingsFields
import com.pokerassistant.ui.setup.SettingsFormState
import com.pokerassistant.ui.setup.SetupScreen
import com.pokerassistant.ui.share.GuestScreen
import com.pokerassistant.ui.theme.GradientBackground
import com.pokerassistant.ui.theme.PokerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Side pots, timed levels, rebuys and end-of-game statistics on screen. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "fr-w360dp-h900dp-xxhdpi")
class NewFeaturesScreenTest {
    @get:Rule val rule = createComposeRule()

    private fun Outcome.ok() = (this as Outcome.Ok).game
    private fun game(settings: Settings) = newGame(listOf("Léa", "Tom", "Sam", "Zoé"), settings, System.currentTimeMillis()).ok()
    private fun Game.bust(winner: Long, vararg losers: Long): Game {
        val paid = losers.associateWith { id -> players.first { it.id == id }.stack }
        return finishHand(HandResult(mapOf(winner to paid.values.sum()), paid), System.currentTimeMillis()).ok()
    }

    private fun show(content: @androidx.compose.runtime.Composable () -> Unit) =
        rule.setContent { PokerTheme { GradientBackground(1) { content() } } }

    private fun shot(name: String) = rule.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")

    @Test
    fun sidePotsAreComputedWhileTyping() {
        show { SidePotsScreen(game(Settings()).players, onBack = {}) }
        listOf(1 to "100", 2 to "300", 3 to "300", 4 to "50").forEach { (id, bet) -> rule.onNodeWithTag("bet-$id").performTextInput(bet) }
        rule.onNodeWithContentDescription("Zoé : couché").performClick()
        rule.onNodeWithText("Pot principal : 350").assertExists()
        rule.onNodeWithText("Pot annexe 1 : 400").assertExists()
        rule.onNodeWithText("À gagner par : Tom, Sam").assertExists()
        shot("side_pots")
    }

    @Test
    fun guestCanOpenTheSidePots() {
        var opened = 0
        show { GuestScreen(game(Settings()), lost = false, {}, {}, onOpenPots = { opened++ }) }
        rule.onNodeWithText("Pots").performClick()
        assertEquals(1, opened)
    }

    @Test
    fun timedGameShowsThePausedClockAndTheRebuyButton() {
        var pauses = 0
        val rebuys = mutableListOf<Long>()
        val g = game(Settings(minutesPerLevel = 15, rebuysEnabled = true)).bust(1, 2).copy(handNumber = 5).togglePause(System.currentTimeMillis())
        show {
            GameScreen(g, true, {}, {}, {}, {}, {}, onShare = {}, onOpenPots = {}, onPause = { pauses++ }, onRebuy = { rebuys += it })
        }
        rule.onNodeWithText("En pause · reste 15:00").assertExists()
        shot("game_timed")
        rule.onNodeWithText("Reprendre").performClick()
        rule.onNodeWithText("Recave de Tom").performScrollTo().performClick()
        assertEquals(1, pauses)
        assertEquals(listOf(2L), rebuys)
    }

    @Test
    fun playersScreenSaysHowLongToWait() {
        val g = game(Settings(rebuysEnabled = true)).bust(1, 2)
        show { PlayersScreen(g, { _, _, _ -> emptyList() }, { _, _ -> emptyList() }, { _, _ -> emptyList() }, { _, _ -> emptyList() }, onBack = {}) }
        rule.onNodeWithText("0 · éliminé, recave dans 3 mains").assertExists()
        rule.onNodeWithContentDescription("Recave de Tom").assertIsNotEnabled()
        shot("players_rebuy_wait")
    }

    @Test
    fun gameOverShowsRankingAndStatistics() {
        val over = game(Settings()).bust(1, 2).bust(3, 4).bust(1, 3)
        show { GameOverScreen(over.winner!!, {}, {}, {}, 2, over.summary()) }
        rule.onNodeWithText("Plus gros gain : Léa, 2\u00A0000 (main 3)").assertExists()
        rule.onNodeWithText("3 mains jouées").performScrollTo()
        shot("game_over_summary")
    }

    @Test
    @Config(sdk = [34], qualifiers = "fr-w360dp-h640dp-xxhdpi")
    fun refusedSettingIsScrolledToAndMarkedUntilFixed() {
        val form = SettingsFormState.from(Settings()).apply { startingStack = "" }
        show { SetupScreen(onOpenRules = {}, form = form) { _, _ -> emptyList() } }
        rule.onNodeWithText("Commencer").performClick()
        rule.onNodeWithText("Le tapis doit être supérieur à 0.").assertIsDisplayed()
        shot("setup_error_small_phone")
        rule.onNodeWithTag("starting-stack").performTextInput("500")
        rule.onNodeWithText("Le tapis doit être supérieur à 0.").assertDoesNotExist()
    }

    /** The text of the bottom bar must stay whole with a large system font. */
    @Test
    @Config(sdk = [34], qualifiers = "fr-w360dp-h900dp-xxhdpi", fontScale = 1.3f)
    fun gameScreenWithALargeFont() {
        show { GameScreen(game(Settings(minutesPerLevel = 15)), true, {}, {}, {}, {}, {}, onShare = {}, onOpenPots = {}, onPause = {}) }
        rule.onNodeWithText("Réglages").assertIsDisplayed()
        shot("game_large_font")
    }

    @Test
    fun settingsOfferTimeAndRebuys() {
        val form = SettingsFormState.from(Settings())
        show { SettingsFields(form, showStartingStack = true) }
        rule.onNodeWithTag("level-unit-minutes").performClick()
        rule.onNodeWithText("Recaves").performClick()
        val s = form.toSettings()
        assertEquals(listOf(15, 1, 6), listOf(s.minutesPerLevel, s.rebuysPerPlayer, s.lastRebuyLevel))
        assertEquals(true, s.rebuysEnabled)
        assertEquals(5, form.rebuysToPlan(6))
        shot("settings_time_rebuys")
    }

    @Test
    @Config(sdk = [34], qualifiers = "fr-w360dp-h1300dp-xxhdpi")
    fun chipCaseAcceptsZeroAndNewValues() {
        val store = ChipCaseStore(RuntimeEnvironment.getApplication())
        show { ChipsScreen(store.load(), 2, store::save, {}, {}) }
        rule.onNodeWithTag("chips-1").performTextInput("0")
        rule.onNodeWithTag("chips-1").assertTextContains("0")
        rule.onNodeWithTag("new-chip-value").performTextInput("500")
        rule.onNodeWithText("Ajouter").assertIsNotEnabled()
        rule.onNodeWithTag("new-chip-value").performTextInput("0")
        rule.onNodeWithText("Ajouter").performClick()
        rule.onNodeWithTag("chips-5000").performTextInput("40")
        assertEquals(mapOf(1 to 0, 5000 to 40), store.load())
        shot("setup_chips_new_value")
        rule.onNodeWithTag("chips-5000").performTextClearance()
        assertEquals(mapOf(1 to 0), store.load())
    }

    @Test
    @Config(sdk = [34], qualifiers = "fr-w360dp-h1300dp-xxhdpi")
    fun chipCaseWithRebuys() {
        val case = mapOf(1 to 100, 5 to 100, 25 to 100, 50 to 50, 100 to 50, 500 to 50, 1000 to 50)
        show { ChipsScreen(case, 6, {}, {}, {}, rebuys = 5) }
        rule.onNodeWithText("À garder pour chaque recave (5 au maximum)").assertExists()
        shot("setup_chips_rebuys")
    }
}
