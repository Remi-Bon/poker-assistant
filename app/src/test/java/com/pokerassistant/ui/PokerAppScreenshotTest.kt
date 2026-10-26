package com.pokerassistant.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.pokerassistant.data.GameStore
import com.pokerassistant.ui.game.sampleGame
import com.pokerassistant.ui.theme.PokerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The whole app on a saved 6-player game. Images are written only by `./gradlew :app:recordRoborazziDebug`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "fr-w360dp-h780dp-xxhdpi")
class PokerAppScreenshotTest {
    @get:Rule val tmp = TemporaryFolder()
    @get:Rule val rule = createComposeRule()

    @Test
    fun gameScreenSixPlayers() {
        val store = GameStore(File(tmp.root, "game.json")).also { it.save(sampleGame()) }
        rule.setContent { PokerTheme { PokerApp(GameViewModel(store)) } }
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/app_game_6_players.png")
    }
}
