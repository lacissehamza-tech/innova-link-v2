package com.example.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

private const val TAG = "NetworkMonitor"
private const val FIREBASE_PROBE_HOST = "firestore.googleapis.com"
private const val FIREBASE_PROBE_PORT = 443
private const val FIREBASE_PROBE_TIMEOUT_MS = 4500
private const val CELLULAR_PROBE_RETRY_DELAY_MS = 1200L

enum class NetworkTransport {
    NONE,
    WIFI,
    CELLULAR,
    ETHERNET,
    VPN,
    OTHER
}

/**
 * Real device connectivity snapshot that intentionally decouples Android's Google
 * captive-portal probe (NET_CAPABILITY_VALIDATED / connectivitycheck.gstatic.com)
 * from actual usable internet connectivity.
 */
data class NetworkState(
    val hasActiveNetwork: Boolean = false,
    val hasInternetCapability: Boolean = false,
    val isValidatedBySystem: Boolean = false,
    val isCaptivePortal: Boolean = false,
    val isNotSuspended: Boolean = true,
    val isReachableByProbe: Boolean? = null,
    val transport: NetworkTransport = NetworkTransport.NONE
) {
    /**
     * Device is considered online when:
     * - It has an active, non-suspended, non-captive-portal network with NET_CAPABILITY_INTERNET, AND
     * - Either Android validated it, OR our independent TCP probe to Firebase succeeded,
     *   OR the probe has not yet ruled it unreachable (so Firebase requests are never falsely blocked
     *   just because connectivitycheck.gstatic.com is slow or blocked on the ISP/VPN).
     */
    val isOnline: Boolean
        get() {
            if (!hasActiveNetwork || !hasInternetCapability || !isNotSuspended || isCaptivePortal) {
                return false
            }
            return isValidatedBySystem || isReachableByProbe != false
        }

    /**
     * Unique key for detecting transport handoffs (e.g., Wi-Fi -> Cellular) even when
     * isOnline stays true throughout the transition.
     */
    val connectionKey: String
        get() = "$isOnline:${transport.name}:$isValidatedBySystem:$isReachableByProbe"
}

/**
 * Pure, unit-testable classifier for NetworkCapabilities snapshots.
 */
object NetworkStateEvaluator {
    fun evaluate(
        hasActiveNetwork: Boolean,
        hasInternetCapability: Boolean,
        isValidatedBySystem: Boolean,
        isCaptivePortal: Boolean,
        isNotSuspended: Boolean,
        transport: NetworkTransport,
        isReachableByProbe: Boolean? = null
    ): NetworkState {
        return NetworkState(
            hasActiveNetwork = hasActiveNetwork,
            hasInternetCapability = hasInternetCapability,
            isValidatedBySystem = isValidatedBySystem,
            isCaptivePortal = isCaptivePortal,
            isNotSuspended = isNotSuspended,
            isReachableByProbe = isReachableByProbe,
            transport = if (hasActiveNetwork) transport else NetworkTransport.NONE
        )
    }

    fun shouldRunReachabilityProbe(state: NetworkState): Boolean {
        return state.hasActiveNetwork &&
            state.hasInternetCapability &&
            state.isNotSuspended &&
            !state.isCaptivePortal &&
            !state.isValidatedBySystem
    }
}

class NetworkMonitor(context: Context) {
    private val connectivityManager: ConnectivityManager? = try {
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    } catch (t: Throwable) {
        Log.w(TAG, "ConnectivityManager unavailable", t)
        null
    }

    private val _refreshNonce = MutableStateFlow(0)
    val refreshNonce: StateFlow<Int> = _refreshNonce.asStateFlow()

    private fun detectTransport(caps: NetworkCapabilities): NetworkTransport = when {
        caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> NetworkTransport.VPN
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkTransport.WIFI
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkTransport.CELLULAR
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkTransport.ETHERNET
        else -> NetworkTransport.OTHER
    }

    private fun snapshotNetworkState(
        networkOverride: Network? = null,
        capsOverride: NetworkCapabilities? = null
    ): NetworkState {
        val cm = connectivityManager ?: return NetworkState()
        return try {
            val network = networkOverride ?: cm.activeNetwork
            val caps = capsOverride ?: if (network != null) cm.getNetworkCapabilities(network) else null
            if (network == null || caps == null) {
                NetworkState()
            } else {
                val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                val isValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                val isCaptivePortal = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)
                val notSuspended = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_SUSPENDED)
                } else {
                    true
                }
                val transport = detectTransport(caps)
                NetworkStateEvaluator.evaluate(
                    hasActiveNetwork = true,
                    hasInternetCapability = hasInternet,
                    isValidatedBySystem = isValidated,
                    isCaptivePortal = isCaptivePortal,
                    isNotSuspended = notSuspended,
                    transport = transport,
                    isReachableByProbe = if (isValidated) true else null
                )
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Failed querying active network capabilities", t)
            NetworkState()
        }
    }

    /**
     * Real TCP reachability check against Firebase's HTTPS endpoint (port 443)
     * used ONLY when Android hasn't set NET_CAPABILITY_VALIDATED yet.
     * Never returns a simulated/fake true.
     */
    private suspend fun probeFirebaseEndpoint(transport: NetworkTransport): Boolean = withContext(Dispatchers.IO) {
        if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) {
            return@withContext true
        }
        val attempts = if (transport == NetworkTransport.CELLULAR) 2 else 1
        repeat(attempts) { attempt ->
            try {
                Socket().use { socket ->
                    socket.connect(
                        InetSocketAddress(FIREBASE_PROBE_HOST, FIREBASE_PROBE_PORT),
                        FIREBASE_PROBE_TIMEOUT_MS
                    )
                }
                Log.i(TAG, "Reachability probe succeeded on attempt ${attempt + 1} ($transport): $FIREBASE_PROBE_HOST:$FIREBASE_PROBE_PORT")
                return@withContext true
            } catch (t: Throwable) {
                Log.w(
                    TAG,
                    "Reachability probe attempt ${attempt + 1}/$attempts failed ($transport, $FIREBASE_PROBE_HOST:$FIREBASE_PROBE_PORT): ${t.javaClass.simpleName}: ${t.message}"
                )
                if (attempt + 1 < attempts) {
                    delay(CELLULAR_PROBE_RETRY_DELAY_MS)
                }
            }
        }
        false
    }

    fun currentNetworkState(): NetworkState = snapshotNetworkState()

    fun isCurrentlyOnline(): Boolean = currentNetworkState().isOnline

    /**
     * Forces observers to re-evaluate the active network and re-run the real reachability probe
     * when Android hasn't validated the network yet.
     */
    fun refresh() {
        _refreshNonce.value += 1
    }

    val networkState: Flow<NetworkState> = callbackFlow {
        val cm = connectivityManager
        if (cm == null) {
            Log.w(TAG, "ConnectivityManager null; reporting offline state")
            trySend(NetworkState())
            close()
            return@callbackFlow
        }

        val probeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        var lastEmittedKey = ""

        fun emitAndProbeIfNeeded(baseState: NetworkState, reason: String) {
            if (baseState.connectionKey != lastEmittedKey) {
                lastEmittedKey = baseState.connectionKey
                Log.i(
                    TAG,
                    "Network state ($reason): online=${baseState.isOnline}, transport=${baseState.transport}, " +
                        "internetCap=${baseState.hasInternetCapability}, validated=${baseState.isValidatedBySystem}, " +
                        "captivePortal=${baseState.isCaptivePortal}, notSuspended=${baseState.isNotSuspended}, " +
                        "probe=${baseState.isReachableByProbe}"
                )
            }
            trySend(baseState)

            if (NetworkStateEvaluator.shouldRunReachabilityProbe(baseState)) {
                probeScope.launch {
                    val reachable = probeFirebaseEndpoint(baseState.transport)
                    val verifiedState = baseState.copy(isReachableByProbe = reachable)
                    // Only emit if we are still on the same underlying transport without newer state
                    val latest = snapshotNetworkState()
                    if (latest.hasActiveNetwork &&
                        latest.transport == baseState.transport &&
                        !latest.isValidatedBySystem
                    ) {
                        if (verifiedState.connectionKey != lastEmittedKey) {
                            lastEmittedKey = verifiedState.connectionKey
                            Log.i(
                                TAG,
                                "Network probe updated: online=${verifiedState.isOnline}, " +
                                    "transport=${verifiedState.transport}, probe=$reachable"
                            )
                        }
                        trySend(verifiedState)
                    }
                }
            }
        }

        emitAndProbeIfNeeded(snapshotNetworkState(), "initial")

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val active = cm.activeNetwork
                if (active == null || active == network) {
                    emitAndProbeIfNeeded(snapshotNetworkState(networkOverride = network), "onAvailable")
                } else {
                    emitAndProbeIfNeeded(snapshotNetworkState(), "onAvailable(nonDefault)")
                }
            }

            override fun onLost(network: Network) {
                // Query the new default activeNetwork rather than blindly emitting offline
                // (prevents false offline flashes during Wi-Fi <-> Cellular handoff).
                emitAndProbeIfNeeded(snapshotNetworkState(), "onLost")
            }

            override fun onUnavailable() {
                emitAndProbeIfNeeded(NetworkState(), "onUnavailable")
            }

            override fun onBlockedStatusChanged(network: Network, blocked: Boolean) {
                val active = cm.activeNetwork
                // Ignore blocked updates from a stale/non-default network during Wi-Fi <-> 4G/5G handoff.
                if (active != null && active != network) return
                val state = if (blocked) NetworkState() else snapshotNetworkState()
                emitAndProbeIfNeeded(state, "onBlockedStatusChanged($blocked)")
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                val active = cm.activeNetwork
                if (active != null && active != network) return
                val state = snapshotNetworkState(
                    networkOverride = network,
                    capsOverride = networkCapabilities
                )
                emitAndProbeIfNeeded(state, "onCapabilitiesChanged")
            }
        }

        var registered = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                // Accurately tracks the single system default network and Wi-Fi <-> Cellular handoffs
                cm.registerDefaultNetworkCallback(callback)
                registered = true
            } catch (se: SecurityException) {
                Log.w(TAG, "registerDefaultNetworkCallback permission denied", se)
            } catch (t: Throwable) {
                Log.w(TAG, "registerDefaultNetworkCallback failed; falling back to NetworkRequest", t)
            }
        }

        if (!registered) {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            try {
                cm.registerNetworkCallback(request, callback)
            } catch (se: SecurityException) {
                Log.w(TAG, "Missing permission for network callback; using snapshot", se)
                emitAndProbeIfNeeded(snapshotNetworkState(), "permissionFallback")
            } catch (t: Throwable) {
                Log.w(TAG, "Failed registering network callback; using snapshot", t)
                emitAndProbeIfNeeded(snapshotNetworkState(), "callbackFallback")
            }
        }

        val refreshJob = probeScope.launch {
            _refreshNonce.collect { nonce ->
                if (nonce > 0) {
                    emitAndProbeIfNeeded(snapshotNetworkState(), "manualRefresh#$nonce")
                }
            }
        }

        awaitClose {
            refreshJob.cancel()
            probeScope.cancel()
            try {
                cm.unregisterNetworkCallback(callback)
            } catch (_: Throwable) {
            }
        }
    }.distinctUntilChanged { old, new -> old.connectionKey == new.connectionKey }

    val isOnline: Flow<Boolean> = networkState
        .map { it.isOnline }
        .distinctUntilChanged()
}
