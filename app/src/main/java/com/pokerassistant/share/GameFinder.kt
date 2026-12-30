package com.pokerassistant.share

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

private const val SEARCH_MS = 8000L

sealed interface JoinResult {
    data class Joined(val address: HostAddress, val code: String) : JoinResult
    data object WrongCode : JoinResult
    data object TooManyTries : JoinResult
    data object NotFound : JoinResult
}

/** Joins the game at [address], or searches the local network for the one that accepts [code] when it is null. */
suspend fun joinGame(context: Context, code: String, address: HostAddress?): JoinResult {
    if (address != null) return tryHost(address, code)
    var refused: JoinResult = JoinResult.NotFound
    val joined = withTimeoutOrNull(SEARCH_MS) {
        hostsNearby(context).mapNotNull { host ->
            tryHost(host, code).also { if (it != JoinResult.NotFound && it !is JoinResult.Joined) refused = it } as? JoinResult.Joined
        }.firstOrNull()
    }
    return joined ?: refused
}

private suspend fun tryHost(host: HostAddress, code: String): JoinResult = when (fetchGame(host, code)) {
    is FetchResult.Ok -> JoinResult.Joined(host, code)
    FetchResult.WrongCode -> JoinResult.WrongCode
    FetchResult.TooManyTries -> JoinResult.TooManyTries
    FetchResult.Unreachable -> JoinResult.NotFound
}

private fun hostsNearby(context: Context): Flow<HostAddress> = callbackFlow {
    val nsd = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
    if (nsd == null) {
        close()
        return@callbackFlow
    }
    // Resolved one at a time: older Android versions refuse two at once.
    val found = Channel<NsdServiceInfo>(Channel.UNLIMITED)
    launch { for (service in found) nsd.resolve(service)?.let { send(it) } }
    val listener = object : NsdManager.DiscoveryListener {
        override fun onServiceFound(service: NsdServiceInfo) { found.trySend(service) }
        override fun onServiceLost(service: NsdServiceInfo) = Unit
        override fun onDiscoveryStarted(type: String) = Unit
        override fun onDiscoveryStopped(type: String) = Unit
        override fun onStartDiscoveryFailed(type: String, error: Int) { close() }
        override fun onStopDiscoveryFailed(type: String, error: Int) = Unit
    }
    nsd.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
    awaitClose {
        try {
            nsd.stopServiceDiscovery(listener)
        } catch (_: IllegalArgumentException) {
            // It never started.
        }
    }
}

@Suppress("DEPRECATION") // the replacement needs Android 14
private suspend fun NsdManager.resolve(service: NsdServiceInfo): HostAddress? = suspendCancellableCoroutine { done ->
    resolveService(service, object : NsdManager.ResolveListener {
        override fun onServiceResolved(info: NsdServiceInfo) {
            val ip = info.attributes[IP_ATTRIBUTE]?.toString(Charsets.UTF_8)
            done.resume(ip?.let { HostAddress.parse("$it:${info.port}") })
        }
        override fun onResolveFailed(info: NsdServiceInfo, error: Int) = done.resume(null)
    })
}
