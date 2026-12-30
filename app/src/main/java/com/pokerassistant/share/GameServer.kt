package com.pokerassistant.share

import kotlinx.serialization.encodeToString
import java.io.IOException
import java.io.InputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.SynchronousQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

const val DEFAULT_PORT = 8080
internal const val CODE_HEADER = "X-Code"
internal const val MAX_WRONG_CODES = 10
private const val MAX_REQUEST_BYTES = 8192
private const val MAX_REPORT_BYTES = 1024
private const val MAX_CONNECTIONS = 32
private const val READ_TIMEOUT_MS = 5000

/**
 * Tiny HTTP server on the local network. `GET /` is the web page; `GET /state` is the current [game] as JSON;
 * `POST /report` hands a [HandReport] to [onReport], which returns false to refuse it. The last two need [code] in the
 * [CODE_HEADER] header. An address that sends [MAX_WRONG_CODES] wrong codes is refused until sharing restarts.
 * Listens on [address] only. Throws [IOException] when no port can be opened.
 */
class GameServer(
    address: InetAddress, private val code: String, private val page: ByteArray,
    private val onReport: (HandReport) -> Boolean, private val game: () -> SharedGame,
) {
    private val socket = try {
        ServerSocket(DEFAULT_PORT, MAX_CONNECTIONS, address)
    } catch (_: IOException) {
        ServerSocket(0, MAX_CONNECTIONS, address) // port taken: any free one
    }
    private val workers = ThreadPoolExecutor(0, MAX_CONNECTIONS, 10, TimeUnit.SECONDS, SynchronousQueue())
    private val wrongCodes = ConcurrentHashMap<InetAddress, Int>()

    val port: Int get() = socket.localPort

    init {
        thread(name = "game-server", isDaemon = true) {
            while (!socket.isClosed) {
                val client = try {
                    socket.accept()
                } catch (_: IOException) {
                    continue // closed by stop(), or a client that gave up
                }
                try {
                    workers.execute { answer(client) }
                } catch (_: RejectedExecutionException) {
                    client.close()
                }
            }
        }
    }

    fun stop() {
        socket.close()
        workers.shutdownNow()
    }

    private fun answer(client: Socket) {
        try {
            client.use {
                it.soTimeout = READ_TIMEOUT_MS
                val input = it.getInputStream().buffered()
                val lines = readHead(input)?.split("\r\n") ?: return
                val (method, path) = lines.first().split(" ").let { p -> p.getOrNull(0) to p.getOrNull(1)?.substringBefore('?') }
                fun header(name: String) =
                    lines.drop(1).firstOrNull { l -> l.startsWith("$name:", ignoreCase = true) }?.substringAfter(':')?.trim()
                fun withCode(answer: () -> ByteArray) = refusal(it.inetAddress, header(CODE_HEADER)) ?: answer()
                val out = it.getOutputStream()
                when {
                    method == "GET" && path == "/" -> out.write(response("200 OK", "text/html; charset=utf-8", page))
                    method == "GET" && path == "/state" -> out.write(
                        withCode { response("200 OK", "application/json; charset=utf-8", shareJson.encodeToString(game()).toByteArray()) },
                    )
                    method == "POST" && path == "/report" -> out.write(withCode { report(input, header("Content-Length")) })
                    path in listOf("/", "/state", "/report") -> out.write(response("405 Method Not Allowed"))
                    else -> out.write(response("404 Not Found"))
                }
                out.flush()
            }
        } catch (_: IOException) {
            // The guest left: they will ask again.
        }
    }

    /** Null when [sentCode] is right. */
    private fun refusal(from: InetAddress, sentCode: String?): ByteArray? {
        if ((wrongCodes[from] ?: 0) >= MAX_WRONG_CODES) return response("429 Too Many Requests")
        if (sentCode != code) {
            wrongCodes.merge(from, 1, Int::plus)
            return response("403 Forbidden")
        }
        return null
    }

    private fun report(input: InputStream, length: String?): ByteArray {
        val size = length?.toIntOrNull()?.takeIf { it in 1..MAX_REPORT_BYTES } ?: return response("400 Bad Request")
        val body = ByteArray(size)
        var read = 0
        while (read < size) read += input.read(body, read, size - read).also { if (it < 0) return response("400 Bad Request") }
        val report = try {
            shareJson.decodeFromString<HandReport>(body.toString(Charsets.UTF_8))
        } catch (_: IllegalArgumentException) { // includes SerializationException
            return response("400 Bad Request")
        }
        return response(if (onReport(report)) "204 No Content" else "409 Conflict")
    }

    /** Request line and headers, or null when the request is too long or cut short. */
    private fun readHead(input: InputStream): String? {
        val head = StringBuilder()
        while (head.length < MAX_REQUEST_BYTES) {
            val byte = input.read()
            if (byte < 0) return null
            head.append(byte.toChar())
            if (head.endsWith("\r\n\r\n")) return head.toString()
        }
        return null
    }

    private fun response(status: String, type: String = "text/plain", body: ByteArray = ByteArray(0)): ByteArray =
        ("HTTP/1.1 $status\r\nContent-Type: $type\r\nContent-Length: ${body.size}\r\n" +
            "Cache-Control: no-store\r\nX-Content-Type-Options: nosniff\r\nConnection: close\r\n\r\n").toByteArray() + body
}
