package com.example

import com.example.core.network.NetworkStateEvaluator
import com.example.core.network.NetworkTransport
import com.example.core.security.StartupDestination
import com.example.core.security.StartupRouteResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies real-world network classification decoupling NET_CAPABILITY_VALIDATED
 * (Google connectivitycheck.gstatic.com probe) from actual usable internet connectivity,
 * Wi-Fi <-> Cellular handoff detection, and separation from Firebase readiness.
 */
class NetworkMonitorTests {

    @Test
    fun validatedWifiAndCellular_reportOnlineWithoutProbe() {
        val wifi = NetworkStateEvaluator.evaluate(
            hasActiveNetwork = true,
            hasInternetCapability = true,
            isValidatedBySystem = true,
            isCaptivePortal = false,
            isNotSuspended = true,
            transport = NetworkTransport.WIFI
        )
        assertTrue(wifi.isOnline)
        assertEquals(NetworkTransport.WIFI, wifi.transport)
        assertFalse(NetworkStateEvaluator.shouldRunReachabilityProbe(wifi))

        val cellular = NetworkStateEvaluator.evaluate(
            hasActiveNetwork = true,
            hasInternetCapability = true,
            isValidatedBySystem = true,
            isCaptivePortal = false,
            isNotSuspended = true,
            transport = NetworkTransport.CELLULAR
        )
        assertTrue(cellular.isOnline)
        assertEquals(NetworkTransport.CELLULAR, cellular.transport)
        assertFalse(NetworkStateEvaluator.shouldRunReachabilityProbe(cellular))

        // Handoff changes connectionKey so UI/sync triggers reconnect cleanly
        assertNotEquals(wifi.connectionKey, cellular.connectionKey)
    }

    @Test
    fun unvalidatedWifiOrCellular_isNotFalselyOfflineWhenGstaticBlocked() {
        // Pending probe (null) -> stay optimistically online so Firebase requests actually run
        val unvalidatedPending = NetworkStateEvaluator.evaluate(
            hasActiveNetwork = true,
            hasInternetCapability = true,
            isValidatedBySystem = false,
            isCaptivePortal = false,
            isNotSuspended = true,
            transport = NetworkTransport.WIFI,
            isReachableByProbe = null
        )
        assertTrue(unvalidatedPending.isOnline)
        assertTrue(NetworkStateEvaluator.shouldRunReachabilityProbe(unvalidatedPending))

        // Probe to firestore.googleapis.com:443 succeeded -> definitely online
        val probeOk = unvalidatedPending.copy(isReachableByProbe = true)
        assertTrue(probeOk.isOnline)

        // Real TCP probe failed -> accurately reports offline
        val probeFailed = unvalidatedPending.copy(isReachableByProbe = false)
        assertFalse(probeFailed.isOnline)
    }

    @Test
    fun noNetworkOrCaptivePortalOrSuspended_reportsOffline() {
        val noNetwork = NetworkStateEvaluator.evaluate(
            hasActiveNetwork = false,
            hasInternetCapability = false,
            isValidatedBySystem = false,
            isCaptivePortal = false,
            isNotSuspended = true,
            transport = NetworkTransport.NONE
        )
        assertFalse(noNetwork.isOnline)
        assertFalse(NetworkStateEvaluator.shouldRunReachabilityProbe(noNetwork))

        val captive = NetworkStateEvaluator.evaluate(
            hasActiveNetwork = true,
            hasInternetCapability = true,
            isValidatedBySystem = false,
            isCaptivePortal = true,
            isNotSuspended = true,
            transport = NetworkTransport.WIFI
        )
        assertFalse(captive.isOnline)
        assertFalse(NetworkStateEvaluator.shouldRunReachabilityProbe(captive))

        val suspended = NetworkStateEvaluator.evaluate(
            hasActiveNetwork = true,
            hasInternetCapability = true,
            isValidatedBySystem = true,
            isCaptivePortal = false,
            isNotSuspended = false,
            transport = NetworkTransport.CELLULAR
        )
        assertFalse(suspended.isOnline)
    }

    @Test
    fun internetOnline_withFirebaseFailure_doesNotForceGuestMode() {
        assertEquals(
            StartupDestination.AUTH,
            StartupRouteResolver.resolvePostSplashDestination(
                isFirebaseReady = false,
                hasSignedInUser = false,
                isGuestPreview = false
            )
        )
        assertEquals(
            StartupDestination.AUTHENTICATED_HOME,
            StartupRouteResolver.resolvePostSplashDestination(
                isFirebaseReady = false,
                hasSignedInUser = true,
                isGuestPreview = false
            )
        )
    }
}
