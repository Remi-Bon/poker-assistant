package com.pokerassistant.ui.game

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.pokerassistant.domain.BlindLevel
import com.pokerassistant.domain.Game
import com.pokerassistant.domain.PlayerStatus
import com.pokerassistant.domain.Settings
import com.pokerassistant.domain.levelIndexAt
import com.pokerassistant.ui.theme.GradientBackground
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
@Config(sdk = [34], qualifiers = "fr-w360dp-h780dp-xxhdpi")
class GameScreenScreenshotTest {
    @get:Rule val rule = createComposeRule()

    private fun capture(game: Game, file: String) {
        rule.setContent {
            PokerTheme {
                // The app root draws the gradient behind every screen; do the same here.
                GradientBackground(game.settings.levelIndexAt(game.handNumber)) {
                    GameScreen(game, canAdvance = true, onNextHand = {}, onOpenRules = {}, onOpenPlayers = {}, onOpenSettings = {}, onUndo = {})
                }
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
            // Long name, absent and eliminated players first, so they show without scrolling the strip.
            names = listOf("Léa", "Tom", "Sam", "Marie-Antoinette", "Emma", "Noah", "Inès", "Max", "Zoé", "Jean-Christophe"),
            stacks = listOf(1850, 1400, 2100, 12500, 600, 1300, 900, 1750, 1000, 950),
        ).let { g ->
            g.copy(
                players = g.players.map {
                    when (it.name) {
                        "Emma" -> it.copy(status = PlayerStatus.ABSENT)
                        "Noah" -> it.copy(status = PlayerStatus.ELIMINATED, stack = 0)
                        else -> it
                    }
                },
            )
        },
        "game_10_players",
    )

    @Test
    fun hugeBlinds() = capture(
        sampleGame(
            stacks = listOf(1234567, 1400, 2100, 900, 1750, 1000),
            settings = Settings(handsPerLevel = 4, levels = sampleLevels + BlindLevel(100000, 200000)),
            handNumber = 17,
        ),
        "game_huge_blinds",
    )
}
