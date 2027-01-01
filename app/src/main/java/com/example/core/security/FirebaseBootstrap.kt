package com.example.core.security

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val FIRESTORE_CACHE_SIZE_BYTES = 50L * 1024L * 1024L // 50 MB bounded LRU

/**
 * Health report produced by [FirebaseBootstrap.initialize] so the UI can cleanly
 * decide between Authenticated Cloud mode and Standalone Local mode.
 */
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

/**
 * Pure, deterministic startup routing decision helper used by Compose shell and unit tests.
 */
object StartupRouteResolver {
    fun resolvePostSplashDestination(
        isFirebaseReady: Boolean,
        hasSignedInUser: Boolean,
        isGuestPreview: Boolean,
        forceLocalFallback: Boolean = false,
        requiresBiometricUnlock: Boolean = false,
        isBiometricUnlocked: Boolean = true
    ): StartupDestination {
        // Guest Preview is strictly opt-in; never hijack the user into Guest Mode on network/Firebase failure.
        if (isGuestPreview) {
            return StartupDestination.STANDALONE_LOCAL_HOME
        }
        if (forceLocalFallback) {
            return if (hasSignedInUser) {
                if (requiresBiometricUnlock && !isBiometricUnlocked) {
                    StartupDestination.BIOMETRIC_LOCK
                } else {
                    StartupDestination.AUTHENTICATED_HOME
                }
            } else {
                StartupDestination.AUTH
            }
        }
        if (!hasSignedInUser || !isFirebaseReady) {
            return if (hasSignedInUser && !isFirebaseReady) {
                if (requiresBiometricUnlock && !isBiometricUnlocked) {
                    StartupDestination.BIOMETRIC_LOCK
                } else {
                    StartupDestination.AUTHENTICATED_HOME
                }
            } else {
                StartupDestination.AUTH
            }
        }
        return if (requiresBiometricUnlock && !isBiometricUnlocked) {
            StartupDestination.BIOMETRIC_LOCK
        } else {
            StartupDestination.AUTHENTICATED_HOME
        }
    }
}

/** Alias matching architecture naming conventions. */
typealias StartupRouterResolver = StartupRouteResolver

/**
 * Safe Firebase bootstrapper and lazy accessor layer.
 * Configures explicit Firestore persistent cache settings and prevents uncaught startup errors.
 */
object FirebaseBootstrap {
    private const val TAG = "FirebaseBootstrap"
    private val configuredDbIds = mutableSetOf<String>()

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

    @Synchronized
    fun initialize(context: Context, intent: Intent?): FirebaseHealthState {
        val appContext = context.applicationContext ?: context
        val startMs = System.currentTimeMillis()
        var firebaseReady = false
        var appCheckReady = false
        var authReady = false
        var lastError: String? = null

        try {
            val apps = FirebaseApp.getApps(appContext)
            var app = if (apps.isEmpty()) {
                logI("Initializing default FirebaseApp...")
                FirebaseApp.initializeApp(appContext)
            } else {
                apps.firstOrNull() ?: FirebaseApp.getInstance()
            }

            if (app == null) {
                val fallbackOptions = buildFallbackOptionsFromBuildConfig()
                if (fallbackOptions != null) {
                    logW(
                        "FirebaseApp.initializeApp returned null (pkg=${appContext.packageName}); " +
                            "retrying with explicit FirebaseOptions.Builder from google-services.json BuildConfig."
                    )
                    app = FirebaseApp.initializeApp(appContext, fallbackOptions)
                } else {
                    logW(
                        "Fallback FirebaseOptions unavailable (pkg=${appContext.packageName}): " +
                            "BuildConfig FIREBASE_APP_ID or FIREBASE_API_KEY is blank."
                    )
                }
            }

            if (app != null) {
                firebaseReady = true
                val opts = app.options
                logI(
                    "FirebaseApp ready (name=${app.name}, projectId=${opts.projectId}, " +
                        "storageBucket=${opts.storageBucket}, appId=${opts.applicationId})."
                )
            } else {
                lastError = "FirebaseApp.initializeApp returned null (BuildConfig Firebase options missing)."
                logW(lastError)
            }
        } catch (t: Throwable) {
            val causeDetail = t.cause?.let { c ->
                " (cause=${c::class.java.simpleName}: ${c.localizedMessage ?: c.message ?: "unknown"})"
            }.orEmpty()
            lastError = "${t::class.java.simpleName}: ${t.localizedMessage ?: t.message ?: "unknown"}$causeDetail"
            logE("FirebaseApp initialization failed — keeping user session and reporting Firebase error", t)
        }

        if (firebaseReady) {
            appCheckReady = configureAppCheckSafely(appContext, intent)
            authReady = safeFirebaseAuth() != null
            if (!authReady && lastError == null) {
                lastError = "FirebaseAuth unavailable"
            }
            if (BuildConfig.DEBUG && !appCheckReady) {
                logW("Debug App Check not fully configured; verify Console enforcement.")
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
                "appCheck=${state.appCheckConfigured}, auth=${state.authAvailable}"
        )
        return state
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

    private fun buildFallbackOptionsFromBuildConfig(): FirebaseOptions? {
        val appId = BuildConfig.FIREBASE_APP_ID.trim()
        val apiKey = BuildConfig.FIREBASE_API_KEY.trim()
        val projectId = BuildConfig.FIREBASE_PROJECT_ID.trim()
        val databaseUrl = BuildConfig.FIREBASE_DATABASE_URL.trim()
        val storageBucket = BuildConfig.FIREBASE_STORAGE_BUCKET.trim()
        val gcmSenderId = BuildConfig.FIREBASE_GCM_SENDER_ID.trim()

        logI(
            "Firebase BuildConfig check: appId=${appId.isNotEmpty()}, apiKey=${apiKey.isNotEmpty()}, " +
                "projectId=${projectId.isNotEmpty()}, dbUrl=${databaseUrl.isNotEmpty()}, " +
                "bucket=${storageBucket.isNotEmpty()}, senderId=${gcmSenderId.isNotEmpty()}"
        )

        if (appId.isEmpty() || apiKey.isEmpty()) return null

        return FirebaseOptions.Builder()
            .setApplicationId(appId)
            .setApiKey(apiKey)
            .apply {
                if (projectId.isNotEmpty()) setProjectId(projectId)
                if (databaseUrl.isNotEmpty()) setDatabaseUrl(databaseUrl)
                if (storageBucket.isNotEmpty()) setStorageBucket(storageBucket)
                if (gcmSenderId.isNotEmpty()) setGcmSenderId(gcmSenderId)
            }
            .build()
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

    @Synchronized
    fun safeFirestore(databaseId: String): FirebaseFirestore? {
        if (databaseId.isBlank() || !isFirebaseAppInitialized()) return null
        return try {
            val instance = if (databaseId == "(default)") {
                FirebaseFirestore.getInstance()
            } else {
                FirebaseFirestore.getInstance(databaseId)
            }
            if (databaseId !in configuredDbIds) {
                runCatching {
                    val settings = FirebaseFirestoreSettings.Builder()
                        .setLocalCacheSettings(
                            PersistentCacheSettings.newBuilder()
                                .setSizeBytes(FIRESTORE_CACHE_SIZE_BYTES)
                                .build()
                        )
                        .build()
                    instance.firestoreSettings = settings
                    logI("Firestore persistent cache settings configured (50MB).")
                }.onFailure { err ->
                    // Safe if Firestore was already started before settings were applied.
                    logW("Firestore settings already locked: ${err.javaClass.simpleName}")
                }
                configuredDbIds.add(databaseId)
            }
            instance
        } catch (t: Throwable) {
            logE("Failed to obtain FirebaseFirestore instance", t)
            null
        }
    }

    fun safeStorage(): FirebaseStorage? {
        if (!isFirebaseAppInitialized()) return null
        return try {
            FirebaseStorage.getInstance()
        } catch (t: Throwable) {
            logW("Failed to obtain FirebaseStorage", t)
            null
        }
    }

    fun safeFunctions(): FirebaseFunctions? {
        if (!isFirebaseAppInitialized()) return null
        return try {
            FirebaseFunctions.getInstance()
        } catch (t: Throwable) {
            logW("Failed to obtain FirebaseFunctions", t)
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
