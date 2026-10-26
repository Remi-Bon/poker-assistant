package com.pokerassistant.ui.game

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.pokerassistant.domain.Player
import com.pokerassistant.ui.theme.GradientBackground
import com.pokerassistant.ui.theme.PokerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Visual check of the game-over screen. Images are written only by `./gradlew :app:recordRoborazziDebug`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "fr-w360dp-h780dp-xxhdpi")
class GameOverScreenshotTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun winner() {
        rule.setContent {
            PokerTheme {
                GradientBackground(levelIndex = 2) {
                    GameOverScreen(Player(1, "Léa", 3000), onUndo = {}, onNewGame = {}, levelIndex = 2)
                }
            }
        }
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/game_over.png")
    }
}
