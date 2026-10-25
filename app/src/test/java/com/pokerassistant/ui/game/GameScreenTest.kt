package com.pokerassistant.ui.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.pokerassistant.domain.BlindLevel
import com.pokerassistant.domain.Game
import com.pokerassistant.domain.Player
import com.pokerassistant.domain.Roles
import com.pokerassistant.domain.Settings
import com.pokerassistant.ui.components.formatStack
import com.pokerassistant.ui.theme.PokerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Level 2 is 50/100, level 3 is 100/200; with 4 hands per level, hand 7 is on level 2. */
internal val sampleLevels = listOf(BlindLevel(25, 50), BlindLevel(50, 100), BlindLevel(100, 200), BlindLevel(200, 400))

internal fun sampleGame(
    names: List<String> = listOf("Léa", "Tom", "Sam", "Inès", "Max", "Zoé"),
    stacks: List<Long> = listOf(1850, 1400, 2100, 900, 1750, 1000),
    settings: Settings = Settings(handsPerLevel = 4, levels = sampleLevels),
    handNumber: Int = 7,
): Game {
    val players = names.mapIndexed { i, name -> Player(i + 1L, name, stacks.getOrElse(i) { 1000 }) }
    val roles = if (players.size == 2) Roles(1, 1, 2) else Roles(1, 2, 3)
    return Game(players, settings, handNumber, roles, nextPlayerId = players.size + 1L)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GameScreenTest {
    @get:Rule val rule = createComposeRule()

    private fun show(game: Game, onUndo: (() -> Unit)? = {}) {
        rule.setContent {
            PokerTheme {
                GameScreen(
                    game = game, canAdvance = true, onNextHand = {},
                    onOpenRules = {}, onOpenPlayers = {}, onOpenSettings = {}, onUndo = onUndo,
                )
            }
        }
    }

    @Test
    fun showsHandLevelAndBlinds() {
        show(sampleGame())
        rule.onNodeWithText("MAIN 7 · NIVEAU 2").assertExists()
        rule.onNodeWithText("50 / 100").assertExists()
        rule.onNodeWithText("Prochain niveau dans 2 mains · 100 / 200").assertExists()
    }

    @Test
    fun nextLevelLineSaysOneHandInSingular() {
        show(sampleGame(handNumber = 8))
        rule.onNodeWithText("Prochain niveau dans 1 main · 100 / 200").assertExists()
    }

    @Test
    fun nextLevelLineHiddenWhenEscalationDisabled() {
        show(sampleGame(settings = Settings(escalationEnabled = false, handsPerLevel = 4, levels = sampleLevels)))
        rule.onNodeWithText("MAIN 7 · NIVEAU 1").assertExists()
        rule.onNodeWithText("Prochain niveau", substring = true).assertDoesNotExist()
    }

    @Test
    fun stacksHiddenWhenTrackingDisabled() {
        show(sampleGame(settings = Settings(chipTrackingEnabled = false, handsPerLevel = 4, levels = sampleLevels)))
        rule.onNodeWithText("Léa", useUnmergedTree = true).assertExists()
        rule.onNodeWithText(formatStack(1850), useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun stacksShownWhenTrackingEnabled() {
        show(sampleGame())
        rule.onNodeWithText(formatStack(1850), useUnmergedTree = true).assertExists()
    }

    @Test
    fun nextHandButtonCallsCallbackAndIsDisabledWhenCannotAdvance() {
        var clicks = 0
        var canAdvance by mutableStateOf(true)
        rule.setContent {
            PokerTheme {
                GameScreen(
                    sampleGame(), canAdvance = canAdvance, onNextHand = { clicks++ },
                    onOpenRules = {}, onOpenPlayers = {}, onOpenSettings = {}, onUndo = null,
                )
            }
        }
        rule.onNodeWithText("Main suivante").assertIsEnabled().performClick()
        assertEquals(1, clicks)
        canAdvance = false
        rule.onNodeWithText("Main suivante").assertIsNotEnabled().performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun secondaryActionsCallTheirCallbacks() {
        val calls = mutableListOf<String>()
        rule.setContent {
            PokerTheme {
                GameScreen(
                    sampleGame(), canAdvance = true, onNextHand = {},
                    onOpenRules = { calls += "rules" }, onOpenPlayers = { calls += "players" },
                    onOpenSettings = { calls += "settings" }, onUndo = { calls += "undo" },
                )
            }
        }
        listOf("Règles", "Joueurs", "Réglages", "Annuler").forEach { rule.onNodeWithText(it).performClick() }
        assertEquals(listOf("rules", "players", "settings", "undo"), calls)
    }

    @Test
    fun undoActionHiddenWhenNothingToUndo() {
        show(sampleGame(), onUndo = null)
        rule.onNodeWithText("Annuler").assertDoesNotExist()
        rule.onNodeWithText("Règles").assertExists()
    }

    @Test
    fun tenPlayersAllRendered() {
        val names = listOf("Léa", "Tom", "Sam", "Inès", "Max", "Zoé", "Hugo", "Emma", "Noah", "Jade")
        show(sampleGame(names = names))
        names.forEach { rule.onNodeWithText(it, useUnmergedTree = true).assertExists() }
    }

    @Test
    fun eachRoleBadgeAppearsOnItsPlayer() {
        show(sampleGame())
        listOf("Dealer" to "Léa", "Petite blind" to "Tom", "Grosse blind" to "Sam").forEach { (role, name) ->
            rule.onAllNodesWithContentDescription(role).assertCountEquals(1)
            rule.onNode(hasText(name) and hasContentDescription(role)).assertExists()
        }
    }

    @Test
    fun headsUpDealerCarriesDealerAndSmallBlind() {
        show(sampleGame(names = listOf("Léa", "Tom")))
        rule.onAllNodesWithContentDescription("Dealer").assertCountEquals(1)
        rule.onAllNodesWithContentDescription("Petite blind").assertCountEquals(1)
        rule.onAllNodesWithContentDescription("Grosse blind").assertCountEquals(1)
        rule.onNode(hasText("Léa") and hasContentDescription("Dealer") and hasContentDescription("Petite blind"))
            .assertExists()
        rule.onNode(hasText("Tom") and hasContentDescription("Grosse blind")).assertExists()
    }
}
