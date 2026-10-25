package com.pokerassistant.ui.game

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.pokerassistant.domain.Game
import com.pokerassistant.ui.theme.PokerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Visual check against the mockup. Images are written only by `./gradlew :app:recordRoborazziDebug`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xxhdpi")
class GameScreenScreenshotTest {
    @get:Rule val rule = createComposeRule()

    private fun capture(game: Game, file: String) {
        rule.setContent {
            PokerTheme {
                GameScreen(game, canAdvance = true, onNextHand = {}, onOpenRules = {}, onOpenPlayers = {}, onOpenSettings = {}, onUndo = {})
            }
        }
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/$file.png")
    }

    @Test
    fun sixPlayers() = capture(sampleGame(), "game_6_players")

    @Test
    fun headsUp() = capture(sampleGame(names = listOf("Léa", "Tom")), "game_2_players")

    @Test
    fun tenPlayers() = capture(
        sampleGame(
            names = listOf("Léa", "Tom", "Sam", "Inès", "Max", "Zoé", "Marie-Antoinette", "Emma", "Noah", "Jean-Christophe"),
            stacks = listOf(1850, 1400, 2100, 900, 1750, 1000, 12500, 600, 1300, 950),
        ),
        "game_10_players",
    )
}
