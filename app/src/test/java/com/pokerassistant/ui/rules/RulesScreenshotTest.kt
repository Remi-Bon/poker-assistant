package com.pokerassistant.ui.rules

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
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
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xxhdpi")
class RulesScreenshotTest {
    @get:Rule val rule = createComposeRule()

    private fun capture(file: String) {
        rule.setContent {
            PokerTheme {
                // The app root draws the gradient behind every screen; do the same here.
                GradientBackground(levelIndex = 4) { RulesScreen(onBack = {}) }
            }
        }
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/$file.png")
    }

    @Test
    fun handsTab() = capture("rules_hands")

    /** Tall viewport so all ten hands (including the long straight definition) show at once. */
    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h2300dp-xxhdpi")
    fun handsTabAllTen() = capture("rules_hands_all")
}
