package com.pokerassistant.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.pokerassistant.ui.theme.PokerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ControlsTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun primaryButtonCallsOnClickAndDisabledDoesNot() {
        var clicks = 0
        rule.setContent {
            PokerTheme {
                Column {
                    PrimaryButton("Commencer", { clicks++ })
                    PrimaryButton("Inactif", { clicks += 100 }, enabled = false)
                }
            }
        }
        rule.onNodeWithText("Commencer").assertHeightIsAtLeast(54.dp).performClick()
        rule.onNodeWithText("Inactif").assertIsNotEnabled().performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun glassButtonShowsItsTextAndIsAtLeast48dpTall() {
        var clicked = false
        rule.setContent { PokerTheme { GlassButton("Retour", { clicked = true }) } }
        rule.onNodeWithText("Retour").assertIsDisplayed().assertHeightIsAtLeast(48.dp).performClick()
        assertTrue(clicked)
    }

    @Test
    fun disabledGlassButtonIsNotEnabledAndDoesNotClick() {
        var clicked = false
        rule.setContent { PokerTheme { GlassButton("Ajouter", { clicked = true }, enabled = false) } }
        rule.onNodeWithText("Ajouter").assertIsNotEnabled().performClick()
        assertTrue(!clicked)
    }

    @Test
    fun screenTitleIsAHeading() {
        rule.setContent { PokerTheme { ScreenTitle("Nouvelle partie") } }
        assertTrue(SemanticsProperties.Heading in rule.onNodeWithText("Nouvelle partie").fetchSemanticsNode().config)
    }
}
