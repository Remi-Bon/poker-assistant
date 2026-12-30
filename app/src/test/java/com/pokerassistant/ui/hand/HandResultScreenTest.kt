package com.pokerassistant.ui.hand

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.pokerassistant.domain.GameError
import com.pokerassistant.domain.HandResult
import com.pokerassistant.domain.Player
import com.pokerassistant.domain.PlayerStatus
import com.pokerassistant.share.HandReport
import com.pokerassistant.ui.theme.PokerTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HandResultScreenTest {
    @get:Rule val rule = createComposeRule()

    private val players = listOf(Player(1, "Léa", 1000), Player(2, "Tom", 1000), Player(3, "Sam", 1000))
    private var validated: HandResult? = null
    private var skips = 0
    private var cancels = 0

    private fun show(list: List<Player> = players, errors: List<GameError> = emptyList(), blinds: Map<Long, Long> = emptyMap(), reports: () -> Map<Long, HandReport> = { emptyMap() }) {
        rule.setContent {
            PokerTheme {
                HandResultScreen(
                    list, onValidate = { validated = it; errors }, onSkip = { skips++ }, onCancel = { cancels++ }, blinds = blinds, reports = reports(),
                )
            }
        }
    }

    private fun tap(name: String) = rule.onNodeWithText(name).performScrollTo().performClick()

    private fun winner(name: String, id: Long, gain: String) {
        tap(name)
        rule.onNodeWithTag("gain-$id").performTextInput(gain)
    }

    private fun next() = rule.onNodeWithText("Suivant").performClick()

    private fun validate() = rule.onNodeWithText("Valider").performClick()

    @Test
    fun selectingWinnerAndPayerValidatesBalancedResult() {
        show()
        winner("Léa", 1, "300")
        next()
        tap("Tom")
        validate()
        assertEquals(HandResult(mapOf(1L to 300L), mapOf(2L to 300L)), validated)
    }

    @Test
    fun severalPayersSplitEvenlyByDefault() {
        show()
        winner("Léa", 1, "300")
        next()
        tap("Tom")
        tap("Sam")
        rule.onNodeWithTag("share-2").assertTextContains("150")
        rule.onNodeWithTag("share-3").assertTextContains("150")
        rule.onNodeWithText("À répartir : 0").assertExists()
        validate()
        assertEquals(HandResult(mapOf(1L to 300L), mapOf(2L to 150L, 3L to 150L)), validated)
    }

    private val four = players + Player(4, "Max", 1000)
    private val blinds = mapOf(2L to 10L, 3L to 20L) // Tom small, Sam big

    @Test
    fun postedBlindsAreCountedAndTheRestIsSharedByTheOtherPayers() {
        show(four, blinds = blinds)
        winner("Léa", 1, "330")
        next()
        rule.onNodeWithText("À répartir : 300").assertExists()
        tap("Max")
        validate()
        assertEquals(HandResult(mapOf(1L to 330L), mapOf(2L to 10L, 3L to 20L, 4L to 300L)), validated)
    }

    @Test
    fun tappingABlindMakesItAnOrdinaryPayerThenRemovesIt() {
        show(four, blinds = blinds)
        winner("Léa", 1, "310")
        next()
        tap("Sam")
        rule.onNodeWithTag("share-3").assertTextContains("300")
        rule.onNodeWithTag("share-2").assertTextContains("10")
        tap("Sam")
        rule.onNodeWithTag("share-3").assertDoesNotExist()
    }

    @Test
    fun winningBlindDoesNotPayAndASingleLoserPaysEverything() {
        show(blinds = blinds)
        winner("Sam", 3, "10")
        next()
        rule.onNodeWithTag("share-3").assertDoesNotExist()
        rule.onNodeWithTag("share-2").assertTextContains("10")
        rule.onNodeWithText("Retour").performClick()
        winner("Léa", 1, "290")
        next()
        rule.onNodeWithTag("share-2").assertTextContains("300")
    }

    private fun report(id: Long, won: Boolean, amount: Long) = id to HandReport(1, id, won, amount)

    @Test
    fun reportsFillTheFormAndTheHostCompletesTheOthers() {
        show(four, blinds = blinds, reports = { mapOf(report(1, true, 330), report(4, false, 200)) })
        rule.onNodeWithText("Annonce : gagné 330").assertExists()
        rule.onNodeWithTag("gain-1").assertTextContains("330")
        next()
        rule.onNodeWithTag("share-4").assertTextContains("200")
        rule.onNodeWithTag("share-2").assertTextContains("10")
        rule.onNodeWithText("À répartir : 100").assertExists()
        tap("Sam") // the big blind has no phone and called
        validate()
        assertEquals(HandResult(mapOf(1L to 330L), mapOf(2L to 10L, 3L to 120L, 4L to 200L)), validated)
    }

    @Test
    fun aCorrectedReportReplacesTheFirstAndKeepsWhatTheHostTypedForOthers() {
        var reports by mutableStateOf(mapOf(report(2, true, 50)))
        show(reports = { reports })
        winner("Léa", 1, "300")
        rule.runOnIdle { reports = mapOf(report(2, false, 300)) }
        rule.onNodeWithTag("gain-2").assertDoesNotExist()
        rule.onNodeWithTag("gain-1").assertTextContains("300")
        next()
        rule.onNodeWithTag("share-2").assertTextContains("300")
        rule.runOnIdle { reports = mapOf(report(2, false, 0)) }
        rule.onNodeWithTag("share-2").assertDoesNotExist()
        assertEquals(null, validated)
    }

    @Test
    fun editedShareStopsAutomaticSplitAndShowsRemainder() {
        show()
        winner("Léa", 1, "300")
        next()
        tap("Tom")
        rule.onNodeWithTag("share-2").performTextReplacement("3000") // manual edit
        rule.onNodeWithText("À répartir : -2\u00A0700").assertExists()
        tap("Sam")
        rule.onNodeWithText("À répartir : -2\u00A0700").assertExists()
    }

    @Test
    fun nonDigitsAreDroppedAndGainIsCappedAt12Digits() {
        show()
        tap("Léa")
        rule.onNodeWithTag("gain-1").performTextInput("1a2b3")
        rule.onNodeWithTag("gain-1").assertTextContains("123")
        rule.onNodeWithTag("gain-1").performTextInput("45678901234567")
        rule.onNodeWithTag("gain-1").assertTextContains("123456789012")
    }

    @Test
    fun nonNumericOrEmptyGainShowsErrorAndDoesNotCallValidate() {
        show()
        tap("Léa")
        next()
        rule.onNodeWithText("Saisis le gain de chaque gagnant.").assertExists()
        rule.onNodeWithTag("gain-1").performTextInput("abc")
        next()
        rule.onNodeWithText("Saisis le gain de chaque gagnant.").assertExists()
        rule.onNodeWithText("Valider").assertDoesNotExist()
        assertNull(validated)
    }

    @Test
    fun noWinnerShowsErrorAndDoesNotAdvance() {
        show()
        next()
        rule.onNodeWithText("Choisis au moins un gagnant.").assertExists()
        rule.onNodeWithText("Qui a payé ?").assertDoesNotExist()
        assertNull(validated)
    }

    @Test
    fun selectedWinnerRowIsStillACheckedCheckbox() {
        show()
        rule.onNodeWithText("Léa").assertIsOff()
        tap("Léa")
        rule.onNodeWithText("Léa").assertIsOn()
        rule.onNodeWithText("Tom").assertIsOff()
    }

    @Test
    fun playerRowsHideTheAvatarInitialFromAccessibility() {
        show()
        listOf("L", "T", "S").forEach { rule.onNodeWithText(it).assertDoesNotExist() }
    }

    @Test
    fun winnerCannotBeSelectedAsPayer() {
        show()
        winner("Léa", 1, "300")
        next()
        rule.onNodeWithText("Léa").assertIsNotEnabled()
    }

    @Test
    fun errorsReturnedByValidateAreShown() {
        show(errors = listOf(GameError.PAYMENT_EXCEEDS_STACK))
        winner("Léa", 1, "300")
        next()
        tap("Tom")
        validate()
        rule.onNodeWithText("Un joueur paie plus que son tapis.").assertExists()
    }

    @Test
    fun absentAndEliminatedPlayersNotListed() {
        show(
            players + Player(4, "Max", 500, PlayerStatus.ABSENT) + Player(5, "Zoé", 0, PlayerStatus.ELIMINATED),
        )
        rule.onNodeWithText("Léa").assertExists()
        rule.onNodeWithText("Max").assertDoesNotExist()
        rule.onNodeWithText("Zoé").assertDoesNotExist()
    }

    @Test
    fun skipCallsOnSkip() {
        show()
        rule.onNodeWithText("Sans résultat").performClick()
        rule.onNodeWithText("Saisir le résultat").performClick() // keeps the hand open
        rule.onNodeWithText("Sans résultat").performClick()
        rule.onNodeWithText("Terminer la main").performClick()
        assertEquals(1, skips)
    }

    @Test
    fun cancelCallsOnCancel() {
        show()
        rule.onNodeWithText("Annuler").performClick()
        assertEquals(1, cancels)
    }
}
