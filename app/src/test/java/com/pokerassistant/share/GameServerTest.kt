package com.pokerassistant.share

import com.pokerassistant.domain.Game
import com.pokerassistant.domain.Outcome
import com.pokerassistant.domain.Settings
import com.pokerassistant.domain.finishHand
import com.pokerassistant.domain.newGame
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL

class GameServerTest {
    private var game: Game? = ((newGame(listOf("Léa", "Tom", "Sam"), Settings()) as Outcome.Ok).game.finishHand() as Outcome.Ok).game
    private val received = mutableListOf<HandReport>()
    private val server = GameServer(
        InetAddress.getByName("127.0.0.1"), "0427", "<p>é</p>".toByteArray(),
        onReport = { r -> (game?.accepts(r) == true).also { if (it) received += r } },
    ) { sharedGameOf(game, received) }
    private val host = HostAddress("127.0.0.1", server.port)

    @After fun stop() = server.stop()

    private fun fetch(code: String) = runBlocking { fetchGame(host, code) }

    private fun open(path: String) = URL("http://$host$path").openConnection() as HttpURLConnection

    @Test
    fun guestGetsTheLiveGameWithoutItsHistory() {
        assertEquals(FetchResult.Ok(game!!.copy(history = emptyList())), fetch("0427"))
        game = null
        assertEquals(FetchResult.Ok(null), fetch("0427"))
    }

    @Test
    fun wrongCodeIsRefusedThenBlocked() {
        repeat(MAX_WRONG_CODES) { assertEquals(FetchResult.WrongCode, fetch("1111")) }
        assertEquals(FetchResult.TooManyTries, fetch("0427"))
    }

    @Test
    fun onlyThePageIsServedWithoutACode() {
        assertEquals("<p>é</p>", open("/").inputStream.readBytes().toString(Charsets.UTF_8))
        assertEquals(403, open("/state").responseCode)
        assertEquals(404, open("/../game.json").responseCode)
        assertEquals(405, open("/state").apply { requestMethod = "DELETE" }.responseCode)
    }

    private fun send(report: HandReport, code: String = "0427") = runBlocking { sendReport(host, code, report) }

    @Test
    fun guestReportsReachTheHostOnlyWithTheCodeAndForTheCurrentHand() {
        val paid = HandReport(hand = 2, player = 1, won = false, amount = 100)
        assertEquals(SendResult.REFUSED, send(paid, code = "1111"))
        assertEquals(SendResult.REFUSED, send(paid.copy(hand = 1)))
        assertEquals(emptyList<HandReport>(), received)
        assertEquals(SendResult.SENT, send(paid))
        assertEquals(listOf(paid), received)
        assertEquals(listOf(paid), (fetch("0427") as FetchResult.Ok).reports)
    }

    @Test
    fun impossibleReportsAreNotAccepted() {
        val g = game!!
        assertTrue(g.accepts(HandReport(2, 1, false, 0)))
        assertTrue(g.accepts(HandReport(2, 1, true, 5000)))
        listOf(HandReport(2, 9, false, 10), HandReport(2, 1, false, 1001), HandReport(2, 1, false, -1), HandReport(2, 1, true, 0)).forEach {
            assertFalse("$it", g.accepts(it))
        }
        assertFalse(g.copy(settings = g.settings.copy(chipTrackingEnabled = false)).accepts(HandReport(2, 1, false, 10)))
    }

    @Test
    fun brokenReportIsABadRequest() {
        listOf("{", "x".repeat(2000)).forEach { body ->
            val c = open("/report").apply { requestMethod = "POST"; doOutput = true; setRequestProperty("X-Code", "0427") }
            c.outputStream.use { it.write(body.toByteArray()) }
            assertEquals(400, c.responseCode)
        }
    }

    @Test
    fun stoppedServerIsUnreachable() {
        server.stop()
        assertEquals(FetchResult.Unreachable, fetch("0427"))
    }

    @Test
    fun viewHoldsWhatTheWebPageShows() {
        val view = sharedGameOf(game).view!!
        assertEquals(2, view.hand)
        assertEquals("Tom", view.players.single { it.dealer }.name)
        assertEquals("Tom" to "Sam", view.firstPreFlop to view.firstPostFlop)
        val untracked = game!!.copy(settings = game!!.settings.copy(chipTrackingEnabled = false))
        assertTrue(sharedGameOf(untracked).view!!.players.all { it.stack == null })
    }

    @Test
    fun addressesAreParsed() {
        assertEquals(HostAddress("192.168.1.20", 8080), HostAddress.parse(" 192.168.1.20 "))
        assertEquals(HostAddress("192.168.1.20", 45000), HostAddress.parse("http://192.168.1.20:45000/"))
        listOf("", "example.com", "192.168.1", "192.168.1.300", "192.168.1.20:99999").forEach { assertNull(it, HostAddress.parse(it)) }
    }
}
