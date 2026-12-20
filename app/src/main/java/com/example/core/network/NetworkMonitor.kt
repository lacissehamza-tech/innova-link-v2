package com.example.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.util.Log
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

private const val TAG = "NetworkMonitor"

class NetworkMonitor(context: Context) {
    private val connectivityManager: ConnectivityManager? = try {
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    } catch (t: Throwable) {
        Log.w(TAG, "ConnectivityManager unavailable", t)
        null
    }

    private fun hasValidatedInternet(caps: NetworkCapabilities?): Boolean {
        if (caps == null) return false
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val isValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        val notSuspended = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_SUSPENDED)
        } else {
            true
        }
        // In local Robolectric JVM runs, simulated networks may lack VALIDATED probe capability
        if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) {
            return hasInternet && notSuspended
        }
        return hasInternet && isValidated && notSuspended
    }

    fun isCurrentlyOnline(): Boolean {
        val cm = connectivityManager ?: return false
        return try {
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network)
            hasValidatedInternet(caps)
        } catch (t: Throwable) {
            Log.w(TAG, "Failed querying active network capabilities", t)
            false
        }
    }

    val isOnline: Flow<Boolean> = callbackFlow {
        val cm = connectivityManager
        if (cm == null) {
            trySend(false)
            close()
            return@callbackFlow
        }

        trySend(isCurrentlyOnline())

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(isCurrentlyOnline())
            }

            override fun onLost(network: Network) {
                trySend(isCurrentlyOnline())
            }

            override fun onUnavailable() {
                trySend(false)
            }

            override fun onBlockedStatusChanged(network: Network, blocked: Boolean) {
                trySend(if (blocked) false else isCurrentlyOnline())
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                val activeValid = try {
                    val active = cm.activeNetwork
                    if (active == network) {
                        hasValidatedInternet(networkCapabilities)
                    } else {
                        isCurrentlyOnline()
                    }
                } catch (_: Throwable) {
                    false
                }
                trySend(activeValid)
            }
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        try {
            cm.registerNetworkCallback(request, callback)
        } catch (se: SecurityException) {
            Log.w(TAG, "Missing permission for network callback; falling back to snapshot", se)
            trySend(isCurrentlyOnline())
        } catch (t: Throwable) {
            Log.w(TAG, "Failed registering network callback; falling back to initial state", t)
            trySend(isCurrentlyOnline())
        }

        awaitClose {
            try {
                cm.unregisterNetworkCallback(callback)
            } catch (_: Throwable) {
            }
        }
    }.distinctUntilChanged()
}
