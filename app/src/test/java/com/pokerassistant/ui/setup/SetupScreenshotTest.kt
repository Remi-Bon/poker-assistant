package com.pokerassistant.ui.setup

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.github.takahirom.roborazzi.captureRoboImage
import com.pokerassistant.ui.theme.GradientBackground
import com.pokerassistant.ui.theme.PokerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Visual check of the setup form. Images are written only by `./gradlew :app:recordRoborazziDebug`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "fr-w360dp-h900dp-xxhdpi")
class SetupScreenshotTest {
    @get:Rule val rule = createComposeRule()

    private fun show() {
        // The app root draws the gradient behind every screen; do the same here.
        rule.setContent { PokerTheme { GradientBackground(levelIndex = 0) { SetupScreen(onOpenRules = {}) { _, _ -> emptyList() } } } }
    }

    @Test
    fun filledForm() {
        show()
        rule.onNodeWithTag("name-0").performTextInput("Léa")
        rule.onNodeWithTag("name-1").performTextInput("Tom")
        rule.onNodeWithText("Suivi des jetons").performScrollTo().performClick()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/setup_filled.png")
    }

    /** At ten players "Ajouter un joueur" is disabled and must look it. */
    @Test
    @Config(sdk = [34], qualifiers = "fr-w360dp-h1500dp-xxhdpi")
    fun tenPlayers() {
        show()
        repeat(8) { rule.onNodeWithText("Ajouter un joueur").performScrollTo().performClick() }
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/setup_ten_players.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "fr-w360dp-h1100dp-xxhdpi")
    fun chipCase() {
        val case = mapOf(1 to 100, 5 to 100, 25 to 100, 50 to 50, 100 to 50, 500 to 50, 1000 to 50)
        rule.setContent { PokerTheme { GradientBackground(levelIndex = 0) { ChipsScreen(case, 6, {}, {}, {}) } } }
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/setup_chips.png")
    }

    @Test
    fun fixedBlindMode() {
        show()
        rule.onNodeWithText("Fixe").performScrollTo().performClick()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/setup_fixed_mode.png")
    }

    @Test
    fun withError() {
        show()
        rule.onNodeWithTag("starting-stack").performTextReplacement("")
        rule.onNodeWithText("Commencer").performClick()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/setup_error.png")
    }
}
