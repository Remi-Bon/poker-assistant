package com.pokerassistant.ui.rules

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import com.pokerassistant.ui.theme.GradientBackground
import com.pokerassistant.ui.theme.PokerTheme
import org.junit.Assert.assertEquals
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
class RulesScreenshotTest {
    @get:Rule val rule = createComposeRule()

    private fun capture(file: String, tab: String? = null, fontScale: Float = 1f) {
        rule.setContent {
            PokerTheme {
                val d = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(d.density, fontScale)) {
                    // The app root draws the gradient behind every screen; do the same here.
                    GradientBackground(levelIndex = 4) { RulesScreen(onBack = {}) }
                }
            }
        }
        if (tab != null) rule.onNodeWithText(tab).performClick()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/$file.png")
    }

    @Test
    fun handsTab() = capture("rules_hands")

    /** Tall viewport so all ten hands (including the long straight definition) show at once. */
    @Test
    @Config(sdk = [34], qualifiers = "fr-w360dp-h2300dp-xxhdpi")
    fun handsTabAllTen() = capture("rules_hands_all")

    /** Tall viewports so each tab shows whole. */
    @Test
    @Config(sdk = [34], qualifiers = "fr-w360dp-h1500dp-xxhdpi")
    fun flowTab() = capture("rules_deroule", "Déroulé")

    @Test
    @Config(sdk = [34], qualifiers = "fr-w360dp-h780dp-xxhdpi")
    fun relancesTab() = capture("rules_relances", "Relances")

    @Test
    @Config(sdk = [34], qualifiers = "fr-w360dp-h1100dp-xxhdpi")
    fun hardCasesTab() = capture("rules_cas_durs", "Cas durs")

    /** "10" must stay on one line (real font metrics need native graphics, hence this class). */
    @Test
    @Config(sdk = [34], qualifiers = "fr-w360dp-h2300dp-xxhdpi")
    fun rankNumberStaysOnOneLineAtLargeFontScale() {
        capture("rules_hands_x13", fontScale = 1.3f)
        val node = rule.onNodeWithText("10").performScrollTo().fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        assertEquals(1, results.single().lineCount)
    }
}
