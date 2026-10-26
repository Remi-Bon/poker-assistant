package com.pokerassistant.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.pokerassistant.ui.theme.PokerTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FadeEdgeTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun lastItemOfAFadingScrollCanBeScrolledToAndClicked() {
        var clicked = false
        rule.setContent {
            PokerTheme {
                Box(Modifier.height(200.dp)) {
                    Column(Modifier.fillMaxWidth().fadingVerticalScroll(rememberScrollState())) {
                        repeat(30) { Text("Ligne $it", Modifier.height(48.dp)) }
                        GlassButton("Dernier", { clicked = true }, Modifier.testTag("last"))
                    }
                }
            }
        }
        rule.onNodeWithTag("last").performScrollTo().assertIsDisplayed().performClick()
        assertTrue(clicked)
    }

    @Test
    fun fadeBottomEdgeKeepsShortContentVisible() {
        rule.setContent { PokerTheme { Column(Modifier.fadeBottomEdge()) { Text("Court", Modifier.testTag("short")) } } }
        rule.onNodeWithTag("short").assertIsDisplayed()
    }
}
