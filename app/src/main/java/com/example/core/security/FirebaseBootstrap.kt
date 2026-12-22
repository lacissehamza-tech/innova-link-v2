package com.example.core.security

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

data class FirebaseHealthState(
    val isFirebaseReady: Boolean = false,
    val appCheckConfigured: Boolean = false,
    val authAvailable: Boolean = false,
    val errorMessage: String? = null,
    val initializedAtMillis: Long = 0L
)

enum class StartupDestination {
    SPLASH,
    AUTH,
    BIOMETRIC_LOCK,
    AUTHENTICATED_HOME,
    STANDALONE_LOCAL_HOME
}

object StartupRouterResolver {
    fun resolvePostSplashDestination(
        isFirebaseReady: Boolean,
        hasSignedInUser: Boolean,
        isGuestPreview: Boolean,
        forceLocalFallback: Boolean = false,
        requiresBiometricUnlock: Boolean = false,
        isBiometricUnlocked: Boolean = true
    ): StartupDestination {
        if (forceLocalFallback || isGuestPreview) {
            return StartupDestination.STANDALONE_LOCAL_HOME
        }
        if (!isFirebaseReady) {
            return StartupDestination.STANDALONE_LOCAL_HOME
        }
        if (!hasSignedInUser) {
            return StartupDestination.AUTH
        }
        return if (requiresBiometricUnlock && !isBiometricUnlocked) {
            StartupDestination.BIOMETRIC_LOCK
        } else {
            StartupDestination.AUTHENTICATED_HOME
        }
    }
}

typealias StartupRouteResolver = StartupRouterResolver

/**
 * Safe Firebase bootstrapper and lazy accessor layer.
 * Ensures missing Google Play Services, invalid Firebase configuration, or offline state
 * never throws uncaught exceptions on the main thread or freezes the Android 14 splash.
 */
object FirebaseBootstrap {
    private const val TAG = "FirebaseBootstrap"

    private fun logI(msg: String) {
        runCatching { Log.i(TAG, msg) }
    }

    private fun logW(msg: String, t: Throwable? = null) {
        runCatching {
            if (t != null) Log.w(TAG, msg, t) else Log.w(TAG, msg)
        }
    }

    private fun logE(msg: String, t: Throwable? = null) {
        runCatching {
            if (t != null) Log.e(TAG, msg, t) else Log.e(TAG, msg)
        }
    }

    private val _healthState = MutableStateFlow(FirebaseHealthState())
    val healthState: StateFlow<FirebaseHealthState> = _healthState.asStateFlow()

    private val configuredDatabases = ConcurrentHashMap.newKeySet<String>()

    @Synchronized
    fun initialize(context: Context, intent: Intent? = null): FirebaseHealthState {
        val appContext = context.applicationContext ?: context
        val startMs = System.currentTimeMillis()
        var firebaseReady = false
        var appCheckReady = false
        var authReady = false
        var lastError: String? = null

        try {
            val apps = FirebaseApp.getApps(appContext)
            val app = if (apps.isEmpty()) {
                logI("Initializing default FirebaseApp...")
                FirebaseApp.initializeApp(appContext)
            } else {
                apps.firstOrNull() ?: FirebaseApp.getInstance()
            }

            if (app != null) {
                firebaseReady = true
                logI("FirebaseApp ready (name=${app.name}, projectId=${app.options.projectId})")
            } else {
                lastError = "FirebaseApp.initializeApp returned null (check google-services.json)"
                logW(lastError)
            }
        } catch (t: Throwable) {
            lastError = t.localizedMessage ?: t::class.java.simpleName
            logE("FirebaseApp initialization failed - falling back to local standalone", t)
        }

        if (firebaseReady) {
            appCheckReady = configureAppCheckSafely(appContext, intent)
            authReady = safeFirebaseAuth() != null
            if (!authReady && lastError == null) {
                lastError = "FirebaseAuth unavailable"
            }
        }

        val state = FirebaseHealthState(
            isFirebaseReady = firebaseReady,
            appCheckConfigured = appCheckReady,
            authAvailable = authReady,
            errorMessage = lastError,
            initializedAtMillis = System.currentTimeMillis() - startMs
        )
        _healthState.value = state
        logI(
            "Bootstrap complete in ${state.initializedAtMillis}ms: ready=${state.isFirebaseReady}, " +
                "appCheck=${state.appCheckConfigured}, auth=${state.authAvailable}, err=${state.errorMessage}"
        )
        return state
    }

    private fun configureAppCheckSafely(context: Context, intent: Intent?): Boolean {
        return runCatching {
            val clazz = Class.forName("com.example.core.security.AppCheckBootstrap")
            val instance = clazz.kotlin.objectInstance
            val method = clazz.getMethod("configure", Context::class.java, Intent::class.java)
            method.invoke(instance, context, intent) as? Boolean ?: false
        }.getOrDefault(false)
    }

    fun reportRuntimeFailure(reason: String, throwable: Throwable? = null) {
        if (throwable != null) {
            logE("Firebase runtime failure: $reason", throwable)
        } else {
            logW("Firebase runtime failure: $reason")
        }
        val current = _healthState.value
        _healthState.value = current.copy(
            isFirebaseReady = false,
            errorMessage = reason
        )
    }

    fun isFirebaseAppInitialized(): Boolean {
        return try {
            FirebaseApp.getInstance()
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun safeFirebaseAuth(): FirebaseAuth? {
        if (!isFirebaseAppInitialized()) return null
        return try {
            Firebase.auth
        } catch (t: Throwable) {
            logE("Failed to obtain FirebaseAuth instance", t)
            null
        }
    }

    fun safeCurrentUser(): FirebaseUser? {
        return try {
            safeFirebaseAuth()?.currentUser
        } catch (t: Throwable) {
            logW("Failed reading FirebaseAuth.currentUser", t)
            null
        }
    }

    fun safeFirestore(databaseId: String = "(default)"): FirebaseFirestore? {
        if (!isFirebaseAppInitialized()) return null
        val normalizedId = databaseId.trim().ifEmpty { "(default)" }
        return try {
            val db = if (normalizedId == "(default)") {
                FirebaseFirestore.getInstance()
            } else {
                FirebaseFirestore.getInstance(normalizedId)
            }
            if (configuredDatabases.add(normalizedId)) {
                val settings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(
                        PersistentCacheSettings.newBuilder()
                            .setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                            .build()
                    )
                    .build()
                runCatching {
                    db.firestoreSettings = settings
                }.onFailure { t ->
                    logW("Failed applying Firestore settings for databaseId=$normalizedId", t)
                }
            }
            logI("Using Firestore databaseId=$normalizedId")
            db
        } catch (t: Throwable) {
            logE("Failed to obtain FirebaseFirestore(databaseId=$normalizedId)", t)
            null
        }
    }

    fun safeStorage(): FirebaseStorage? {
        if (!isFirebaseAppInitialized()) return null
        return try {
            FirebaseStorage.getInstance()
        } catch (t: Throwable) {
            logE("Failed to obtain FirebaseStorage", t)
            null
        }
    }

    fun safeFunctions(): FirebaseFunctions? {
        if (!isFirebaseAppInitialized()) return null
        return try {
            FirebaseFunctions.getInstance()
        } catch (t: Throwable) {
            logE("Failed to obtain FirebaseFunctions", t)
            null
        }
    }

    fun safeMessaging(): FirebaseMessaging? {
        if (!isFirebaseAppInitialized()) return null
        return try {
            FirebaseMessaging.getInstance()
        } catch (t: Throwable) {
            logW("Failed to obtain FirebaseMessaging", t)
            null
        }
    }
}
