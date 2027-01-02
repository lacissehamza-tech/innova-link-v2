package com.example.data.remote

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.BuildConfig
import com.example.core.i18n.AuthAccountStrings
import com.example.core.security.FirebaseBootstrap
import com.example.core.utils.findActivity
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "Auth"
private const val AUTO_SIGN_IN_TIMEOUT_MS = 4500L
private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

data class LinkedAuthProviders(
    val hasPassword: Boolean = false,
    val hasGoogle: Boolean = false,
    val email: String = ""
) {
    val providerCount: Int get() = (if (hasPassword) 1 else 0) + (if (hasGoogle) 1 else 0)
}

object EmailAuthValidator {
    fun isValidEmail(email: String): Boolean {
        val clean = email.trim()
        return clean.length in 5..160 && EMAIL_REGEX.matches(clean)
    }

    fun isValidPassword(password: String): Boolean = password.length >= 6

    fun isValidDisplayName(displayName: String): Boolean {
        val clean = displayName.trim()
        return clean.length in 2..80
    }

    fun validateRegistration(
        displayName: String,
        email: String,
        password: String,
        confirmPassword: String,
        strings: AuthAccountStrings
    ): String? = when {
        !isValidDisplayName(displayName) -> strings.errorInvalidName
        !isValidEmail(email) -> strings.errorInvalidEmail
        !isValidPassword(password) -> strings.errorWeakPassword
        password != confirmPassword -> strings.errorPasswordMismatch
        else -> null
    }

    fun validateLogin(
        email: String,
        password: String,
        strings: AuthAccountStrings
    ): String? = when {
        !isValidEmail(email) -> strings.errorInvalidEmail
        !isValidPassword(password) -> strings.errorWeakPassword
        else -> null
    }
}

private fun logAuthErrorDebug(action: String, throwable: Throwable) {
    if (!BuildConfig.DEBUG) return
    val code = (throwable as? FirebaseAuthException)?.errorCode
        ?: (throwable as? GetCredentialException)?.type
        ?: "N/A"
    val causeInfo = throwable.cause?.let { "${it::class.java.simpleName}: ${it.message}" } ?: "none"
    Log.e(
        TAG,
        "[$action] type=${throwable::class.java.simpleName} code=$code message=${throwable.message} cause=$causeInfo",
        throwable
    )
}

private fun logFirebaseAuthUnavailableDebug(action: String) {
    if (!BuildConfig.DEBUG) return
    val initError = FirebaseBootstrap.healthState.value.errorMessage ?: "unknown"
    Log.e(TAG, "[$action] FirebaseAuth unavailable (initError=$initError)")
}

fun mapFirebaseAuthError(throwable: Throwable, strings: AuthAccountStrings): String {
    if (throwable is FirebaseNetworkException) {
        return strings.errorNetworkUnavailable
    }
    if (throwable is FirebaseAuthRecentLoginRequiredException) {
        return strings.errorRequiresRecentLogin
    }
    val code = (throwable as? FirebaseAuthException)?.errorCode
    return when (code) {
        "ERROR_INVALID_EMAIL" -> strings.errorInvalidEmail
        "ERROR_WEAK_PASSWORD" -> strings.errorWeakPassword
        "ERROR_EMAIL_ALREADY_IN_USE" -> strings.errorEmailAlreadyInUse
        "ERROR_WRONG_PASSWORD",
        "ERROR_INVALID_CREDENTIAL",
        "ERROR_INVALID_LOGIN_CREDENTIALS",
        "ERROR_USER_NOT_FOUND" -> strings.errorInvalidCredentials
        "ERROR_OPERATION_NOT_ALLOWED" -> strings.errorEmailPasswordDisabled
        "ERROR_TOO_MANY_REQUESTS" -> strings.errorTooManyRequests
        "ERROR_USER_DISABLED" -> strings.errorUserDisabled
        "ERROR_NETWORK_REQUEST_FAILED" -> strings.errorNetworkUnavailable
        "ERROR_REQUIRES_RECENT_LOGIN" -> strings.errorRequiresRecentLogin
        "ERROR_PROVIDER_ALREADY_LINKED" -> strings.errorProviderAlreadyLinked
        "ERROR_CREDENTIAL_ALREADY_IN_USE" -> strings.errorCredentialAlreadyInUse
        else -> throwable.localizedMessage?.takeIf { it.isNotBlank() } ?: strings.errorSignInFailed
    }
}

fun isEmailPasswordProviderUser(user: FirebaseUser?): Boolean {
    if (user == null) return false
    return user.providerData.any { it.providerId == EmailAuthProvider.PROVIDER_ID }
}

fun getLinkedAuthProviders(user: FirebaseUser?): LinkedAuthProviders {
    if (user == null) return LinkedAuthProviders()
    val ids = user.providerData.map { it.providerId }.toSet()
    return LinkedAuthProviders(
        hasPassword = EmailAuthProvider.PROVIDER_ID in ids,
        hasGoogle = GoogleAuthProvider.PROVIDER_ID in ids,
        email = user.email.orEmpty()
    )
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@SuppressLint("DiscouragedApi")
private fun resolveDefaultWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier(
        "default_web_client_id",
        "string",
        context.packageName
    )
    if (resId == 0) return null
    return try {
        context.getString(resId).trim().takeIf { it.isNotEmpty() }
    } catch (_: Exception) {
        null
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager?,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
    @Suppress("UNUSED_PARAMETER") isOnline: Boolean = true
) {
    val auth = ensureFirebaseAuth(context)
    if (auth == null) {
        logFirebaseAuthUnavailableDebug("attemptAutoSignIn")
        Log.w(TAG, "attemptAutoSignIn skipped: FirebaseAuth unavailable.")
        onUnauthenticated()
        return
    }
    if (auth.currentUser != null) {
        Log.i(TAG, "attemptAutoSignIn: existing cached user found.")
        onAuthSuccess()
        return
    }
    if (credentialManager == null) {
        Log.w(TAG, "attemptAutoSignIn skipped: CredentialManager unavailable.")
        onUnauthenticated()
        return
    }
    val activity = context.findActivity()
    if (activity == null) {
        Log.w(TAG, "attemptAutoSignIn skipped: Activity context unavailable.")
        onUnauthenticated()
        return
    }
    val clientId = resolveDefaultWebClientId(context)
    if (clientId == null) {
        Log.w(TAG, "attemptAutoSignIn skipped: default_web_client_id not present.")
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val result = withTimeoutOrNull(AUTO_SIGN_IN_TIMEOUT_MS) {
                credentialManager.getCredential(activity, request)
            }
            val cred = result?.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val signedIn = withTimeoutOrNull(AUTO_SIGN_IN_TIMEOUT_MS) {
                    auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                }
                if (signedIn != null) {
                    onAuthSuccess()
                } else {
                    Log.w(TAG, "Silent Firebase signInWithCredential timed out.")
                    onUnauthenticated()
                }
            } else {
                onUnauthenticated()
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            logAuthErrorDebug("attemptAutoSignIn", t)
            onUnauthenticated()
        }
    }
}

private fun ensureFirebaseAuth(context: Context?): FirebaseAuth? {
    FirebaseBootstrap.safeFirebaseAuth()?.let { return it }
    if (context != null) {
        FirebaseBootstrap.initialize(context, null)
    }
    return FirebaseBootstrap.safeFirebaseAuth()
}

fun signUpWithEmailPassword(
    displayName: String,
    email: String,
    password: String,
    strings: AuthAccountStrings,
    onAuthSuccess: (verificationSent: Boolean) -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    context: Context? = null
) {
    val auth = ensureFirebaseAuth(context)
    if (auth == null) {
        logFirebaseAuthUnavailableDebug("signUpWithEmailPassword")
        onAuthError(strings.errorSignInFailed)
        return
    }
    val cleanName = displayName.trim().take(80)
    val cleanEmail = email.trim()
    scope.launch {
        try {
            val result = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val user = result.user
            if (user == null) {
                onAuthError(strings.errorInvalidCredentials)
                return@launch
            }
            if (cleanName.isNotBlank()) {
                runCatching {
                    val profileUpdates = userProfileChangeRequest {
                        this.displayName = cleanName
                    }
                    user.updateProfile(profileUpdates).await()
                }.onFailure {
                    Log.w(TAG, "Non-fatal displayName profile update warning", it)
                }
            }
            val verificationSent = runCatching {
                user.sendEmailVerification().await()
                true
            }.onFailure {
                Log.w(TAG, "Non-fatal verification email send warning", it)
            }.getOrDefault(false)
            onAuthSuccess(verificationSent)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            logAuthErrorDebug("signUpWithEmailPassword", t)
            onAuthError(mapFirebaseAuthError(t, strings))
        }
    }
}

fun signInWithEmailPassword(
    email: String,
    password: String,
    strings: AuthAccountStrings,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    context: Context? = null
) {
    val auth = ensureFirebaseAuth(context)
    if (auth == null) {
        logFirebaseAuthUnavailableDebug("signInWithEmailPassword")
        onAuthError(strings.errorSignInFailed)
        return
    }
    val cleanEmail = email.trim()
    scope.launch {
        try {
            val result = auth.signInWithEmailAndPassword(cleanEmail, password).await()
            val user = result.user
            if (user == null) {
                onAuthError(strings.errorInvalidCredentials)
                return@launch
            }
            runCatching { user.reload().await() }
            onAuthSuccess()
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            logAuthErrorDebug("signInWithEmailPassword", t)
            onAuthError(mapFirebaseAuthError(t, strings))
        }
    }
}

fun sendPasswordResetEmail(
    email: String,
    strings: AuthAccountStrings,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope,
    context: Context? = null
) {
    val auth = ensureFirebaseAuth(context)
    if (auth == null) {
        logFirebaseAuthUnavailableDebug("sendPasswordResetEmail")
        onError(strings.errorSignInFailed)
        return
    }
    val cleanEmail = email.trim()
    scope.launch {
        try {
            auth.sendPasswordResetEmail(cleanEmail).await()
            onSuccess()
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            logAuthErrorDebug("sendPasswordResetEmail", t)
            onError(mapFirebaseAuthError(t, strings))
        }
    }
}

suspend fun sendEmailVerificationLink(user: FirebaseUser): Result<Unit> {
    return try {
        user.sendEmailVerification().await()
        Result.success(Unit)
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Log.w(TAG, "sendEmailVerification failed", t)
        Result.failure(t)
    }
}

suspend fun reloadAndCheckEmailVerified(user: FirebaseUser): Result<Boolean> {
    return try {
        user.reload().await()
        Result.success(user.isEmailVerified)
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Log.w(TAG, "user.reload failed", t)
        Result.failure(t)
    }
}

suspend fun obtainGoogleIdToken(
    context: Context,
    credentialManager: CredentialManager?,
    strings: AuthAccountStrings
): Result<String> {
    val activity = context.findActivity()
        ?: return Result.failure(IllegalStateException(strings.errorMissingActivity))
    if (credentialManager == null) {
        return Result.failure(IllegalStateException(strings.errorGoogleUnavailable))
    }
    val clientId = resolveDefaultWebClientId(context)
        ?: return Result.failure(IllegalStateException(strings.errorGoogleConfigMissing))
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    return try {
        val cred = credentialManager.getCredential(activity, request).credential
        if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            Result.success(GoogleIdTokenCredential.createFrom(cred.data).idToken)
        } else {
            Result.failure(IllegalStateException(strings.errorUnexpectedCredential))
        }
    } catch (e: GetCredentialCancellationException) {
        Log.w(TAG, "Google credential request cancelled: ${e.message}")
        Result.failure(e)
    } catch (e: NoCredentialException) {
        Log.w(TAG, "No Google credentials available on device: ${e.message}")
        clearCredentialStateSafely(credentialManager)
        Result.failure(IllegalStateException(strings.errorGoogleUnavailable, e))
    } catch (e: GetCredentialException) {
        logAuthErrorDebug("obtainGoogleIdToken", e)
        Result.failure(IllegalStateException(strings.errorSignInFailed, e))
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        logAuthErrorDebug("obtainGoogleIdToken", t)
        Result.failure(t)
    }
}

suspend fun changeUserPassword(
    user: FirebaseUser,
    currentPassword: String?,
    newPassword: String,
    strings: AuthAccountStrings
): Result<Unit> {
    if (!EmailAuthValidator.isValidPassword(newPassword)) {
        return Result.failure(IllegalArgumentException(strings.errorWeakPassword))
    }
    return try {
        val email = user.email.orEmpty()
        if (!currentPassword.isNullOrBlank() && email.isNotBlank()) {
            val cred = EmailAuthProvider.getCredential(email, currentPassword)
            user.reauthenticate(cred).await()
        }
        user.updatePassword(newPassword).await()
        Result.success(Unit)
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Result.failure(IllegalStateException(mapFirebaseAuthError(t, strings), t))
    }
}

suspend fun linkEmailPasswordAccount(
    user: FirebaseUser,
    email: String,
    password: String,
    strings: AuthAccountStrings
): Result<Unit> {
    if (!EmailAuthValidator.isValidEmail(email)) {
        return Result.failure(IllegalArgumentException(strings.errorInvalidEmail))
    }
    if (!EmailAuthValidator.isValidPassword(password)) {
        return Result.failure(IllegalArgumentException(strings.errorWeakPassword))
    }
    return try {
        val cred = EmailAuthProvider.getCredential(email.trim(), password)
        user.linkWithCredential(cred).await()
        runCatching { user.reload().await() }
        Result.success(Unit)
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Result.failure(IllegalStateException(mapFirebaseAuthError(t, strings), t))
    }
}

suspend fun linkGoogleAccount(
    context: Context,
    user: FirebaseUser,
    credentialManager: CredentialManager?,
    strings: AuthAccountStrings
): Result<Unit> {
    val tokenResult = obtainGoogleIdToken(context, credentialManager, strings)
    val idToken = tokenResult.getOrElse { err ->
        return Result.failure(IllegalStateException(mapFirebaseAuthError(err, strings), err))
    }
    return try {
        user.linkWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
        runCatching { user.reload().await() }
        Result.success(Unit)
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Result.failure(IllegalStateException(mapFirebaseAuthError(t, strings), t))
    }
}

suspend fun unlinkAuthProvider(
    user: FirebaseUser,
    providerId: String,
    strings: AuthAccountStrings
): Result<Unit> {
    val linked = getLinkedAuthProviders(user)
    if (linked.providerCount <= 1) {
        return Result.failure(IllegalStateException(strings.errorCannotUnlinkLastProvider))
    }
    return try {
        user.unlink(providerId).await()
        runCatching { user.reload().await() }
        Result.success(Unit)
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Result.failure(IllegalStateException(mapFirebaseAuthError(t, strings), t))
    }
}

suspend fun reauthenticateWithEmailPassword(
    user: FirebaseUser,
    password: String,
    strings: AuthAccountStrings
): Result<Unit> {
    val email = user.email.orEmpty()
    if (email.isBlank()) {
        return Result.failure(IllegalStateException(strings.errorInvalidCredentials))
    }
    return try {
        user.reauthenticate(EmailAuthProvider.getCredential(email, password)).await()
        Result.success(Unit)
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Result.failure(IllegalStateException(mapFirebaseAuthError(t, strings), t))
    }
}

suspend fun reauthenticateWithGoogleAccount(
    context: Context,
    user: FirebaseUser,
    credentialManager: CredentialManager?,
    strings: AuthAccountStrings
): Result<Unit> {
    val tokenResult = obtainGoogleIdToken(context, credentialManager, strings)
    val idToken = tokenResult.getOrElse { err ->
        return Result.failure(IllegalStateException(mapFirebaseAuthError(err, strings), err))
    }
    return try {
        user.reauthenticate(GoogleAuthProvider.getCredential(idToken, null)).await()
        Result.success(Unit)
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Result.failure(IllegalStateException(mapFirebaseAuthError(t, strings), t))
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager?,
    strings: AuthAccountStrings,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val auth = ensureFirebaseAuth(context)
    if (auth == null) {
        logFirebaseAuthUnavailableDebug("onGoogleSignInClicked")
        onAuthError(strings.errorSignInFailed)
        return
    }
    if (credentialManager == null) {
        onAuthError(strings.errorGoogleUnavailable)
        return
    }
    val clientId = resolveDefaultWebClientId(context)
    if (clientId == null) {
        onAuthError(strings.errorGoogleConfigMissing)
        return
    }
    val activity = context.findActivity()
    if (activity == null) {
        onAuthError(strings.errorMissingActivity)
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError(strings.errorUnexpectedCredential)
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: NoCredentialException) {
            Log.w(TAG, "Google Sign-In: no matching credential found; clearing stale state", e)
            clearCredentialStateSafely(credentialManager)
            onAuthError(strings.errorGoogleUnavailable)
        } catch (e: GetCredentialException) {
            logAuthErrorDebug("onGoogleSignInClicked:credential", e)
            val msg = e.message?.lowercase().orEmpty()
            val mapped = when {
                msg.contains("network") || msg.contains("timeout") -> strings.errorNetworkUnavailable
                msg.contains("developer") || msg.contains("configuration") -> strings.errorGoogleConfigMissing
                else -> strings.errorSignInFailed
            }
            onAuthError(mapped)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            logAuthErrorDebug("onGoogleSignInClicked:firebase", t)
            onAuthError(mapFirebaseAuthError(t, strings))
        }
    }
}

suspend fun clearCredentialStateSafely(credentialManager: CredentialManager?) {
    if (credentialManager == null) return
    try {
        credentialManager.clearCredentialState(ClearCredentialStateRequest())
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Log.w(TAG, "Failed to clear credential state: ${t.message}")
    }
}

fun signOutUser(
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                clearCredentialStateSafely(credentialManager)
            } finally {
                runCatching { FirebaseBootstrap.safeFirebaseAuth()?.signOut() }
                    .onFailure { Log.w(TAG, "Firebase signOut warning", it) }
                onSignOutComplete()
            }
        }
    }
}
