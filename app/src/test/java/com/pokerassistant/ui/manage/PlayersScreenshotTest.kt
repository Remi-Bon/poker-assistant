package com.pokerassistant.ui.manage

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.pokerassistant.domain.PlayerStatus
import com.pokerassistant.ui.game.sampleGame
import com.pokerassistant.ui.theme.GradientBackground
import com.pokerassistant.ui.theme.PokerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Visual check of the players screen. Images are written only by `./gradlew :app:recordRoborazziDebug`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "fr-w360dp-h780dp-xxhdpi")
class PlayersScreenshotTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun withAbsentAndEliminatedPlayers() = capture("players")

    // Tall screen: shows the "new player" form that scrolls out of the regular capture.
    @Test
    @Config(sdk = [34], qualifiers = "fr-w360dp-h1300dp-xxhdpi")
    fun tallWithForm() = capture("players_tall")

    private fun capture(file: String) {
        val game = sampleGame(
            names = listOf("Léa", "Marie-Antoinette", "Sam", "Inès", "Max", "Jean-Christophe"),
            stacks = listOf(1850, 1400, 2100, 0, 1750, 1234567),
        ).let { g ->
            g.copy(
                players = g.players.map {
                    when (it.name) {
                        "Sam" -> it.copy(status = PlayerStatus.ABSENT)
                        "Inès" -> it.copy(status = PlayerStatus.ELIMINATED)
                        else -> it
                    }
                },
            )
        }
        rule.setContent {
            PokerTheme {
                GradientBackground(levelIndex = 2) {
                    PlayersScreen(game, { _, _, _ -> emptyList() }, { _, _ -> emptyList() }, { _, _ -> emptyList() }, { _, _ -> emptyList() }, onBack = {})
                }
            }
        }
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/$file.png")
    }
}
