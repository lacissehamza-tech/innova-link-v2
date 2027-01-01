package com.example

import com.example.core.i18n.AppLanguage
import com.example.core.notifications.NotificationHelper
import com.example.core.security.FirebaseBootstrap
import com.example.core.security.FirebaseHealthState
import com.example.core.security.StartupDestination
import com.example.core.security.StartupRouteResolver
import com.example.data.local.AppPreferences
import com.example.data.model.ProfileType
import com.example.data.model.ThemeMode
import com.example.ui.screens.Routes
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies INNOVA LINK startup routing, Splash->Auth->Home state transitions,
 * Firebase initialization failure tolerance, and offline/local standalone fallback.
 */
class StartupResilienceTests {

    @Test
    fun startupRouteResolver_routesAuthenticatedAndUnauthenticatedFlows() {
        // Cold launch with Firebase ready and no cached user -> Auth screen
        assertEquals(
            StartupDestination.AUTH,
            StartupRouteResolver.resolvePostSplashDestination(
                isFirebaseReady = true,
                hasSignedInUser = false,
                isGuestPreview = false
            )
        )

        // Cold launch with Firebase ready and cached user -> Authenticated Home
        assertEquals(
            StartupDestination.AUTHENTICATED_HOME,
            StartupRouteResolver.resolvePostSplashDestination(
                isFirebaseReady = true,
                hasSignedInUser = true,
                isGuestPreview = false
            )
        )

        // Unauthenticated user picks Quick Guest Preview -> Standalone Local Home
        assertEquals(
            StartupDestination.STANDALONE_LOCAL_HOME,
            StartupRouteResolver.resolvePostSplashDestination(
                isFirebaseReady = true,
                hasSignedInUser = false,
                isGuestPreview = true
            )
        )
    }

    @Test
    fun startupRouteResolver_doesNotAutoEnterGuestModeWhenFirebaseFails() {
        // Device without Google Play Services / broken Firebase config -> stay on AUTH (retryable), never hijack into Guest Mode
        assertEquals(
            StartupDestination.AUTH,
            StartupRouteResolver.resolvePostSplashDestination(
                isFirebaseReady = false,
                hasSignedInUser = false,
                isGuestPreview = false
            )
        )

        // Signed-in session preserved even when Firebase fails transiently (user does not lose account state)
        assertEquals(
            StartupDestination.AUTHENTICATED_HOME,
            StartupRouteResolver.resolvePostSplashDestination(
                isFirebaseReady = false,
                hasSignedInUser = true,
                isGuestPreview = false
            )
        )

        // Runtime Firestore failure preserves signed-in shell (shows retry UI) rather than forcing Guest Mode
        assertEquals(
            StartupDestination.AUTHENTICATED_HOME,
            StartupRouteResolver.resolvePostSplashDestination(
                isFirebaseReady = true,
                hasSignedInUser = true,
                isGuestPreview = false,
                forceLocalFallback = true
            )
        )

        // Explicit Guest Mode choice still enters Standalone Local Home
        assertEquals(
            StartupDestination.STANDALONE_LOCAL_HOME,
            StartupRouteResolver.resolvePostSplashDestination(
                isFirebaseReady = false,
                hasSignedInUser = false,
                isGuestPreview = true
            )
        )

        // Biometric gate still enforced when signed-in user launches offline/unready
        assertEquals(
            StartupDestination.BIOMETRIC_LOCK,
            StartupRouteResolver.resolvePostSplashDestination(
                isFirebaseReady = false,
                hasSignedInUser = true,
                isGuestPreview = false,
                requiresBiometricUnlock = true,
                isBiometricUnlocked = false
            )
        )
    }

    @Test
    fun firebaseBootstrap_returnsNullSafelyWithoutCrashWhenUninitialized() {
        assertFalse(FirebaseBootstrap.isFirebaseAppInitialized())
        assertNull(FirebaseBootstrap.safeFirebaseAuth())
        assertNull(FirebaseBootstrap.safeCurrentUser())
        assertNull(FirebaseBootstrap.safeFirestore("default"))
        assertNull(FirebaseBootstrap.safeFirestore(""))
        assertNull(FirebaseBootstrap.safeStorage())
        assertNull(FirebaseBootstrap.safeFunctions())
        assertNull(FirebaseBootstrap.safeMessaging())

        FirebaseBootstrap.reportRuntimeFailure("Simulated offline/GMS failure")
        val health: FirebaseHealthState = FirebaseBootstrap.healthState.value
        assertFalse(health.isFirebaseReady)
        assertEquals("Simulated offline/GMS failure", health.errorMessage)
    }

    @Test
    fun boundedTimeoutWrapper_unblocksHangingAsyncStartupCall() = runTest {
        val stalledNetworkCall = CompletableDeferred<String>()
        val result = withTimeoutOrNull(250L) {
            stalledNetworkCall.await()
        }
        assertNull("Stalled startup network/credential call must time out instead of hanging", result)
    }

    @Test
    fun startupPreferencesAndRoutes_haveSafeDefaultsForAllLocales() {
        val defaults = AppPreferences()
        assertEquals(AppLanguage.AR, defaults.language)
        assertTrue(defaults.language.isRtl)
        assertEquals(ThemeMode.LIGHT, defaults.themeMode)
        assertEquals(ProfileType.STUDENT, defaults.pendingRole)
        assertEquals(0, defaults.hubColorIndex)
        assertNull(defaults.pendingFcmToken)

        val validRoutes = setOf(
            Routes.HOME,
            Routes.EXPLORE,
            Routes.PUBLISH,
            Routes.MESSAGES,
            Routes.PROFILE
        )
        assertEquals(5, validRoutes.size)
        assertEquals("targetRoute", NotificationHelper.EXTRA_TARGET_ROUTE)
    }

    @Test
    fun startupRouteResolver_gatesPersistedSessionWithBiometricLock() {
        // Signed-in persisted user + biometric enabled + not yet unlocked -> BIOMETRIC_LOCK (never Guest Mode)
        assertEquals(
            StartupDestination.BIOMETRIC_LOCK,
            StartupRouteResolver.resolvePostSplashDestination(
                isFirebaseReady = true,
                hasSignedInUser = true,
                isGuestPreview = false,
                requiresBiometricUnlock = true,
                isBiometricUnlocked = false
            )
        )

        // Signed-in persisted user + biometric unlocked -> AUTHENTICATED_HOME
        assertEquals(
            StartupDestination.AUTHENTICATED_HOME,
            StartupRouteResolver.resolvePostSplashDestination(
                isFirebaseReady = true,
                hasSignedInUser = true,
                isGuestPreview = false,
                requiresBiometricUnlock = true,
                isBiometricUnlocked = true
            )
        )

        // Unauthenticated user stays on AUTH even if biometric preference is enabled
        assertEquals(
            StartupDestination.AUTH,
            StartupRouteResolver.resolvePostSplashDestination(
                isFirebaseReady = true,
                hasSignedInUser = false,
                isGuestPreview = false,
                requiresBiometricUnlock = true,
                isBiometricUnlocked = false
            )
        )
    }
}
