package com.pokerassistant.ui.game

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.pokerassistant.domain.BlindLevel
import com.pokerassistant.domain.Game
import com.pokerassistant.domain.Player
import com.pokerassistant.domain.PlayerStatus
import com.pokerassistant.domain.Roles
import com.pokerassistant.domain.Settings
import com.pokerassistant.ui.components.formatStack
import com.pokerassistant.ui.theme.PokerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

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

    private fun SemanticsNodeInteraction.textLayout(): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts)
        return layouts.single()
    }

    @Test
    fun showsHandLevelAndBlinds() {
        show(sampleGame())
        rule.onNodeWithText("MAIN 7 · NIVEAU 2").assertExists()
        rule.onNodeWithText("50 / 100").assertExists()
        rule.onNodeWithText("Prochain niveau dans 2 mains · 100 / 200").assertExists()
    }

    @Test
    fun showsMinimumBetAndRaiseOfTheCurrentLevel() {
        show(sampleGame(handNumber = 9)) // level 3: 100 / 200
        rule.onNodeWithText("Mise min. 200 · relance pré-flop min. à 400").assertExists()
    }

    @Test
    fun showsWhoActsFirst() {
        show(sampleGame())
        rule.onNodeWithText("Parle en premier : Inès avant le flop, Tom après").assertExists()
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
        rule.onAllNodesWithText("Léa", useUnmergedTree = true).onFirst().assertExists()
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
    fun roleCardsNameTheRightPlayers() {
        show(sampleGame())
        rule.onNode(hasText("Léa") and hasText("DEALER")).assertExists()
        rule.onNode(hasText("Tom") and hasText("PETITE BLIND") and hasText("50")).assertExists()
        rule.onNode(hasText("Sam") and hasText("GROSSE BLIND") and hasText("100")).assertExists()
    }

    @Test
    fun headsUpHasOneDealerAndSmallBlindCard() {
        show(sampleGame(names = listOf("Léa", "Tom")))
        rule.onNode(hasText("Léa") and hasText("DEALER · PETITE BLIND")).assertExists()
        rule.onNode(hasText("Tom") and hasText("GROSSE BLIND")).assertExists()
        rule.onAllNodesWithText("PETITE BLIND").assertCountEquals(0)
        rule.onAllNodesWithText("DEALER").assertCountEquals(0)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE) // legacy graphics measures text at ~0 width, so nothing would overflow
    fun tenPlayersAreAllInTheOrderStrip() {
        val names = listOf("Léa", "Tom", "Sam", "Inès", "Max", "Zoé", "Marie-Antoinette", "Emma", "Noah", "Jade")
        assertEquals(16, names[6].length)
        val game = sampleGame(names = names)
        show(game.copy(players = game.players.map { if (it.name == "Noah") it.copy(status = PlayerStatus.ABSENT) else it }))
        names.forEach {
            rule.onNode(hasText(it) and hasAnyAncestor(hasTestTag("order-strip")), useUnmergedTree = true).assertExists()
        }
        val long = rule.onNode(hasText("Marie-Antoinette") and hasAnyAncestor(hasTestTag("order-strip")), useUnmergedTree = true)
        assertEquals(1, long.textLayout().lineCount)
        assertTrue(long.textLayout().isLineEllipsized(0))
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "fr-w360dp-h780dp")
    fun sevenDigitStacksAreNeverEllipsizedInTheOrderStrip() = assertStacksNotEllipsized(1.3f)

    // The test font is narrower than Roboto: the largest scale makes the check able to fail.
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "fr-w360dp-h780dp")
    fun sevenDigitStacksAreNeverEllipsizedInTheOrderStripWithLargestFont() = assertStacksNotEllipsized(2f)

    private fun assertStacksNotEllipsized(fontScale: Float) {
        val game = sampleGame(stacks = listOf(1234567, 2345678, 3456789, 4567890, 5678901, 6789012))
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = fontScale)) {
                PokerTheme {
                    GameScreen(
                        game.copy(settings = game.settings.copy(chipTrackingEnabled = true)),
                        canAdvance = true, onNextHand = {}, onOpenRules = {}, onOpenPlayers = {}, onOpenSettings = {}, onUndo = {},
                    )
                }
            }
        }
        listOf(1234567L, 6789012L).forEach {
            val stack = rule.onNode(hasText(formatStack(it)) and hasAnyAncestor(hasTestTag("order-strip")), useUnmergedTree = true)
            assertFalse("stack $it ellipsized at font scale $fontScale", stack.textLayout().isLineEllipsized(0))
        }
    }

    @Test
    fun bigBlindFontSizeShrinksWithLength() {
        assertEquals(44.sp, bigBlindFontSize("50 / 100"))
        assertEquals(36.sp, bigBlindFontSize("500 / 1\u00A0000"))
        assertEquals(30.sp, bigBlindFontSize("1\u00A0000 / 2\u00A0000"))
        assertEquals(26.sp, bigBlindFontSize("100\u00A0000 / 200\u00A0000"))
    }

    /** softWrap is off, so one line is a given: what matters is that no digit is clipped at the column edge. */
    private fun assertHugeBlindsFit(fontScale: Float) {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = fontScale)) {
                PokerTheme {
                    GameScreen(
                        sampleGame(settings = Settings(handsPerLevel = 4, levels = listOf(BlindLevel(100000, 200000))), handNumber = 1),
                        canAdvance = true, onNextHand = {}, onOpenRules = {}, onOpenPlayers = {}, onOpenSettings = {}, onUndo = {},
                    )
                }
            }
        }
        val layout = rule.onNodeWithText("100\u00A0000 / 200\u00A0000", useUnmergedTree = true).textLayout()
        assertEquals(1, layout.lineCount)
        // Not didOverflowWidth: with softWrap off the paragraph is laid out at the column's max width, so that flag is
        // true even for text that fits. The real check: the text's natural one-line width fits the box it was given.
        val natural = layout.multiParagraph.intrinsics.maxIntrinsicWidth
        assertFalse("blinds clipped at font scale $fontScale: $natural > ${layout.size.width}", natural > layout.size.width + 0.5f)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "fr-w360dp-h780dp")
    fun hugeBlindsFitTheirColumn() = assertHugeBlindsFit(1f)

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "fr-w360dp-h780dp")
    fun hugeBlindsFitTheirColumnWithLargeFont() = assertHugeBlindsFit(1.3f)

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "fr-w360dp-h780dp")
    fun hugeBlindsFitTheirColumnWithLargestFont() = assertHugeBlindsFit(2f)

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "fr-w320dp-h640dp")
    fun hugeBlindsFitANarrowScreenWithLargeFont() = assertHugeBlindsFit(1.3f)

    @Test
    @Config(qualifiers = "fr-w360dp-h640dp")
    fun smallScreenAndLargeFontKeepTheMainButtonReachable() {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.3f)) {
                PokerTheme {
                    GameScreen(sampleGame(), canAdvance = true, onNextHand = {}, onOpenRules = {}, onOpenPlayers = {}, onOpenSettings = {}, onUndo = {})
                }
            }
        }
        rule.onNodeWithText("Main suivante").assertIsDisplayed()
        rule.onNodeWithText("ORDRE AUTOUR DE LA TABLE").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Main suivante").assertIsDisplayed()
    }
}
