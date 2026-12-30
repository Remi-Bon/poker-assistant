package com.pokerassistant.ui.share

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.github.takahirom.roborazzi.captureRoboImage
import com.pokerassistant.share.HandReport
import com.pokerassistant.share.HostAddress
import com.pokerassistant.share.JoinResult
import com.pokerassistant.share.SendResult
import com.pokerassistant.share.ShareInfo
import com.pokerassistant.ui.game.sampleGame
import com.pokerassistant.ui.theme.GradientBackground
import com.pokerassistant.ui.theme.PokerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "fr-w360dp-h780dp-xxhdpi")
class ShareScreensTest {
    @get:Rule val rule = createComposeRule()

    private val address = HostAddress("192.168.1.20", 8080)

    @Test
    fun hostSeesTheCodeAndTheAddress() {
        rule.setContent { PokerTheme { GradientBackground(1) { ShareScreen(ShareInfo("0427", address), { true }, {}, {}, {}) } } }
        rule.onNodeWithText("0427").assertExists()
        rule.onNodeWithText("http://192.168.1.20:8080").assertExists()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/share_host.png")
    }

    @Test
    fun missingNetworkIsExplained() {
        rule.setContent { PokerTheme { ShareScreen(null, { false }, {}, {}, {}) } }
        rule.onNodeWithText("Démarrer le partage").performClick()
        rule.onNodeWithText("Aucun réseau local. Connecte-toi au Wi-Fi ou active le partage de connexion.").assertExists()
    }

    @Test
    fun guestTypesTheCodeAndTheAddressOnlyIfNeeded() {
        val calls = mutableListOf<Pair<String, HostAddress?>>()
        val joined = mutableListOf<JoinResult.Joined>()
        rule.setContent {
            PokerTheme {
                GradientBackground(1) {
                    JoinScreen(null, { code, at ->
                        calls += code to at
                        if (at == null) JoinResult.NotFound else JoinResult.Joined(at, code)
                    }, { joined += it }, {})
                }
            }
        }
        rule.onNodeWithText("Rejoindre").assertIsNotEnabled()
        rule.onNodeWithTag("join-code").performTextInput("04279")
        rule.onNodeWithText("Rejoindre").performClick()
        rule.onNodeWithText("Partie introuvable", substring = true).assertExists()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/share_join.png")
        rule.onNodeWithTag("join-address").performTextInput("192.168.1.20")
        rule.onNodeWithText("Rejoindre").performClick()
        rule.waitForIdle()
        assertEquals(listOf("0427" to null, "0427" to address), calls)
        assertEquals(listOf(JoinResult.Joined(address, "0427")), joined)
    }

    @Test
    fun guestAnnouncesWhatTheyPaid() {
        val sent = mutableStateListOf<HandReport>()
        var me by mutableStateOf<Long?>(null)
        rule.setContent {
            PokerTheme {
                GradientBackground(1) {
                    GuestScreen(
                        sampleGame(), lost = false, {}, {}, me, sent.lastOrNull(), { me = it },
                        send = { sent += it; SendResult.SENT },
                    )
                }
            }
        }
        rule.onNodeWithText("J'ai gagné / payé").performClick()
        rule.onNodeWithText("Tom").performClick()
        rule.onNodeWithText("Envoyer à l'hôte").assertIsNotEnabled()
        rule.onNodeWithText("Payé").performClick()
        rule.onNodeWithTag("report-amount").performTextInput("5000")
        rule.onNodeWithText("Envoyer à l'hôte").performClick()
        rule.onNodeWithText("Refusé", substring = true).assertExists() // more than Tom's stack
        rule.onNodeWithTag("report-amount").performTextReplacement("150")
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/share_report.png")
        rule.onNodeWithText("Envoyer à l'hôte").performClick()
        rule.waitForIdle()
        assertEquals(listOf(HandReport(7, 2, false, 150)), sent)
        rule.onNodeWithText("Annonce : payé 150", substring = true).assertExists()
        rule.onNodeWithText("Corriger mon annonce").assertExists()
    }

    @Test
    fun guestOnlyWatches() {
        rule.setContent { PokerTheme { GradientBackground(1) { GuestScreen(sampleGame(), lost = true, {}, {}) } } }
        rule.onNodeWithText("50 / 100").assertExists()
        rule.onNodeWithText("Connexion perdue, nouvel essai…").assertExists()
        rule.onNodeWithText("Règles").assertExists()
        listOf("Main suivante", "Joueurs", "Réglages", "Annuler").forEach { rule.onNodeWithText(it).assertDoesNotExist() }
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/share_guest.png")
    }
}
