package com.pokerassistant.share

import com.pokerassistant.domain.Game
import com.pokerassistant.domain.GameSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** IPv4 address and port of a host phone, as shown on its screen ("192.168.1.20:8080"). */
data class HostAddress(val ip: String, val port: Int) {
    override fun toString() = "$ip:$port"

    companion object {
        private val pattern = Regex("""(?:http://)?((?:\d{1,3}\.){3}\d{1,3})(?::(\d{1,5}))?/?""")

        /** Null when [text] is not an address; the port may be left out. */
        fun parse(text: String): HostAddress? {
            val (ip, port) = pattern.matchEntire(text.trim())?.destructured ?: return null
            val portNumber = if (port.isEmpty()) DEFAULT_PORT else port.toInt()
            return HostAddress(ip, portNumber).takeIf { portNumber in 1..65535 && ip.split('.').all { it.toInt() <= 255 } }
        }
    }
}

sealed interface FetchResult {
    /** [game] is null while the host is still setting up a game. */
    data class Ok(val game: Game?, val reports: List<HandReport> = emptyList(), val summary: GameSummary? = null) : FetchResult
    data object WrongCode : FetchResult
    data object TooManyTries : FetchResult
    data object Unreachable : FetchResult
}

private const val TIMEOUT_MS = 3000

private fun open(host: HostAddress, path: String, code: String) = (URL("http://$host$path").openConnection() as HttpURLConnection).apply {
    connectTimeout = TIMEOUT_MS
    readTimeout = TIMEOUT_MS
    setRequestProperty(CODE_HEADER, code)
}

enum class SendResult { SENT, REFUSED, UNREACHABLE }

suspend fun sendReport(host: HostAddress, code: String, report: HandReport): SendResult = withContext(Dispatchers.IO) {
    try {
        val connection = open(host, "/report", code)
        try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.outputStream.use { it.write(shareJson.encodeToString(report).toByteArray()) }
            if (connection.responseCode == 204) SendResult.SENT else SendResult.REFUSED
        } finally {
            connection.disconnect()
        }
    } catch (_: IOException) {
        SendResult.UNREACHABLE
    }
}

suspend fun fetchGame(host: HostAddress, code: String): FetchResult = withContext(Dispatchers.IO) {
    try {
        val connection = open(host, "/state", code)
        try {
            when (connection.responseCode) {
                200 -> shareJson.decodeFromString<SharedGame>(connection.inputStream.bufferedReader().readText())
                    .let { FetchResult.Ok(it.gameAt(System.currentTimeMillis()), it.reports, it.view?.summary) }
                403 -> FetchResult.WrongCode
                429 -> FetchResult.TooManyTries
                else -> FetchResult.Unreachable
            }
        } finally {
            connection.disconnect()
        }
    } catch (_: IOException) {
        FetchResult.Unreachable
    } catch (_: IllegalArgumentException) { // not our JSON (includes SerializationException)
        FetchResult.Unreachable
    }
}
