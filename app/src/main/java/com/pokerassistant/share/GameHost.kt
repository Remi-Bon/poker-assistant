package com.pokerassistant.share

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import com.pokerassistant.R
import com.pokerassistant.domain.Game
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.io.IOException
import java.net.Inet4Address
import java.net.NetworkInterface
import java.security.SecureRandom

internal const val SERVICE_TYPE = "_pokerassistant._tcp"
internal const val IP_ATTRIBUTE = "ip"

data class ShareInfo(val code: String, val address: HostAddress)

/** Shares the current [game] on the local network while [info] is not null, and announces it so the app finds it by itself. */
class GameHost(private val context: Context, private val game: () -> Game?) {
    private val _info = MutableStateFlow<ShareInfo?>(null)
    val info: StateFlow<ShareInfo?> = _info
    private val _reports = MutableStateFlow<Map<Long, HandReport>>(emptyMap())
    /** Player id -> what was announced for them. */
    val reports: StateFlow<Map<Long, HandReport>> = _reports
    private var server: GameServer? = null
    private var registration: NsdManager.RegistrationListener? = null
    private val nsd get() = context.getSystemService(Context.NSD_SERVICE) as? NsdManager

    /** False when the phone is on no local network. */
    fun start(): Boolean {
        stop()
        val address = localAddress() ?: return false
        val code = SecureRandom().nextInt(10_000).toString().padStart(4, '0')
        val page = context.resources.openRawResource(R.raw.viewer).use { it.readBytes() }
        val started = try {
            GameServer(address, code, page, ::receive) { sharedGameOf(game(), _reports.value.values) }
        } catch (_: IOException) {
            return false
        }
        server = started
        val host = HostAddress(address.hostAddress!!, started.port)
        announce(host)
        _info.value = ShareInfo(code, host)
        return true
    }

    fun stop() {
        registration?.let { nsd?.unregisterService(it) }
        registration = null
        server?.stop()
        server = null
        _info.value = null
    }

    /** Called from the server's threads. A player's new report replaces the previous one. */
    private fun receive(report: HandReport): Boolean {
        if (game()?.accepts(report) != true) return false
        _reports.update { it + (report.player to report) }
        return true
    }

    /** Forgets the reports of every hand but [hand]: once undone, a hand is announced again. */
    fun keepReportsOf(hand: Int?) = _reports.update { all -> all.filterValues { it.hand == hand } }

    private fun announce(host: HostAddress) {
        val service = NsdServiceInfo().apply {
            serviceName = "Poker Assistant"
            serviceType = SERVICE_TYPE
            port = host.port
            setAttribute(IP_ATTRIBUTE, host.ip) // the resolved host may be an IPv6 address the server does not listen on
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(info: NsdServiceInfo) = Unit
            override fun onRegistrationFailed(info: NsdServiceInfo, error: Int) = Unit // guests can still type the address
            override fun onServiceUnregistered(info: NsdServiceInfo) = Unit
            override fun onUnregistrationFailed(info: NsdServiceInfo, error: Int) = Unit
        }
        registration = listener.takeIf { nsd != null }
        nsd?.registerService(service, NsdManager.PROTOCOL_DNS_SD, listener)
    }
}

/** IPv4 address on the Wi-Fi or on this phone's own hotspot; never the mobile network's. */
private fun localAddress(): Inet4Address? = try {
    NetworkInterface.getNetworkInterfaces().toList()
        .filter { it.isUp && !it.isLoopback && MOBILE_OR_VPN.none { prefix -> it.name.startsWith(prefix) } }
        .sortedByDescending { "wlan" in it.name }
        .flatMap { it.inetAddresses.toList() }
        .filterIsInstance<Inet4Address>().firstOrNull { it.isSiteLocalAddress }
} catch (_: IOException) {
    null
}

private val MOBILE_OR_VPN = listOf("rmnet", "ccmni", "pdp", "wwan", "tun", "ppp", "radio", "dummy")
