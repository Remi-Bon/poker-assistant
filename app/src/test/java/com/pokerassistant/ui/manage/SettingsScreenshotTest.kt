package com.pokerassistant.ui.manage

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.github.takahirom.roborazzi.captureRoboImage
import com.pokerassistant.domain.Settings
import com.pokerassistant.ui.theme.GradientBackground
import com.pokerassistant.ui.theme.PokerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Visual check of the in-game settings. Images are written only by `./gradlew :app:recordRoborazziDebug`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "fr-w360dp-h780dp-xxhdpi")
class SettingsScreenshotTest {
    @get:Rule val rule = createComposeRule()

    private fun show() {
        // The app root draws the gradient behind every screen; do the same here.
        rule.setContent {
            PokerTheme {
                GradientBackground(levelIndex = 0) { SettingsScreen(Settings(), onChange = { emptyList() }, onBack = {}) }
            }
        }
    }

    @Test
    fun defaults() {
        show()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/settings_default.png")
    }

    @Test
    fun fixedMode() {
        show()
        rule.onNodeWithText("Fixe").performClick()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/settings_fixed.png")
    }

    @Test
    fun noEscalation() {
        show()
        rule.onNodeWithText("Aucune").performClick()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/settings_off.png")
    }

    @Test
    fun withError() {
        show()
        rule.onNodeWithTag("start-big-blind").performTextReplacement("")
        rule.onNodeWithText("Enregistrer").performClick()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/settings_error.png")
    }
}
