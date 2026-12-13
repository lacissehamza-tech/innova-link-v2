package com.example.data.remote

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.core.i18n.AuthAccountStrings
import com.example.core.security.FirebaseBootstrap
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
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

fun mapFirebaseAuthError(throwable: Throwable, strings: AuthAccountStrings): String {
    if (throwable is FirebaseNetworkException) {
        return strings.errorNetworkUnavailable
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
        else -> throwable.localizedMessage ?: strings.errorInvalidCredentials
    }
}

fun isEmailPasswordProviderUser(user: FirebaseUser?): Boolean {
    if (user == null) return false
    return user.providerData.any { it.providerId == "password" }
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
    isOnline: Boolean = true
) {
    val auth = FirebaseBootstrap.safeFirebaseAuth()
    if (auth == null) {
        Log.w(TAG, "attemptAutoSignIn skipped: FirebaseAuth unavailable.")
        onUnauthenticated()
        return
    }
    if (auth.currentUser != null) {
        Log.i(TAG, "attemptAutoSignIn: existing cached user found.")
        onAuthSuccess()
        return
    }
    if (!isOnline) {
        Log.i(TAG, "attemptAutoSignIn skipped while offline.")
        onUnauthenticated()
        return
    }
    if (credentialManager == null) {
        Log.w(TAG, "attemptAutoSignIn skipped: CredentialManager unavailable.")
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
                credentialManager.getCredential(context, request)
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
            Log.d(TAG, "Silent auto sign-in unavailable: ${t.message}")
            onUnauthenticated()
        }
    }
}

fun signUpWithEmailPassword(
    displayName: String,
    email: String,
    password: String,
    strings: AuthAccountStrings,
    onAuthSuccess: (verificationSent: Boolean) -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope
) {
    val auth = FirebaseBootstrap.safeFirebaseAuth()
    if (auth == null) {
        onAuthError(strings.errorNetworkUnavailable)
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
            Log.e(TAG, "Email sign-up failed", t)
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
    scope: CoroutineScope
) {
    val auth = FirebaseBootstrap.safeFirebaseAuth()
    if (auth == null) {
        onAuthError(strings.errorNetworkUnavailable)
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
            Log.e(TAG, "Email sign-in failed", t)
            onAuthError(mapFirebaseAuthError(t, strings))
        }
    }
}

fun sendPasswordResetEmail(
    email: String,
    strings: AuthAccountStrings,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope
) {
    val auth = FirebaseBootstrap.safeFirebaseAuth()
    if (auth == null) {
        onError(strings.errorNetworkUnavailable)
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
            Log.e(TAG, "Password reset failed", t)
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

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager?,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val auth = FirebaseBootstrap.safeFirebaseAuth()
    if (auth == null) {
        onAuthError("Firebase Authentication is unavailable on this device. Use Quick Guest Preview for local access.")
        return
    }
    if (credentialManager == null) {
        onAuthError("Google Credential Manager is unavailable on this device. Use Quick Guest Preview for local access.")
        return
    }
    val clientId = resolveDefaultWebClientId(context)
    if (clientId == null) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
        return
    }
    val activity = context as? Activity
    if (activity == null) {
        onAuthError("Activity context required for Google Sign-In")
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
                onAuthError("Unexpected credential type")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.e(TAG, "Google Sign-In failed", t)
            onAuthError(t.localizedMessage ?: "Sign in failed")
        }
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
                credentialManager?.clearCredentialState(ClearCredentialStateRequest())
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to clear credential state: ${t.message}")
            } finally {
                runCatching { FirebaseBootstrap.safeFirebaseAuth()?.signOut() }
                    .onFailure { Log.w(TAG, "Firebase signOut warning", it) }
                onSignOutComplete()
            }
        }
    }
}
