package com.pokerassistant.ui.hand

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.github.takahirom.roborazzi.captureRoboImage
import com.pokerassistant.ui.game.sampleGame
import com.pokerassistant.ui.theme.GradientBackground
import com.pokerassistant.ui.theme.PokerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Visual check of both hand-result steps. Images are written only by `./gradlew :app:recordRoborazziDebug`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "fr-w360dp-h780dp-xxhdpi")
class HandResultScreenshotTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun blindsAlreadyCounted() {
        rule.setContent {
            PokerTheme {
                GradientBackground(levelIndex = 2) {
                    HandResultScreen(sampleGame().players, { emptyList() }, {}, {}, blinds = mapOf(2L to 50L, 3L to 100L))
                }
            }
        }
        rule.onNodeWithText("Léa").performClick()
        rule.onNodeWithTag("gain-1").performTextInput("450")
        rule.onNodeWithText("Suivant").performClick()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/hand_result_blinds.png")
    }

    @Test
    fun winnersThenPayers() {
        val players = sampleGame(names = listOf("Léa", "Marie-Antoinette", "Sam", "Inès", "Max", "Zoé")).players
        rule.setContent {
            PokerTheme {
                GradientBackground(levelIndex = 2) {
                    HandResultScreen(players, onValidate = { emptyList() }, onSkip = {}, onCancel = {})
                }
            }
        }
        rule.onNodeWithText("Léa").performClick()
        rule.onNodeWithTag("gain-1").performTextInput("300")
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/hand_result_winners.png")

        rule.onNodeWithText("Suivant").performClick()
        rule.onNodeWithText("Marie-Antoinette").performClick()
        rule.onNodeWithText("Sam").performClick()
        rule.onNodeWithTag("share-3").performTextInput("1") // manual edit: unbalanced, shows the error ink
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/hand_result_payers.png")
    }
}
