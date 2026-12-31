package com.example.data.local

import android.content.Context
import android.util.Log
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.i18n.AppLanguage
import com.example.data.model.ProfileType
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private const val TAG = "PreferencesManager"
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "innova_link_prefs")

data class AppPreferences(
    val language: AppLanguage = AppLanguage.AR,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val biometricEnabled: Boolean = false,
    val aiConsentGranted: Boolean = false,
    val analyticsOptIn: Boolean = false,
    val pendingDisplayName: String = "",
    val pendingRole: ProfileType = ProfileType.STUDENT,
    val pendingUniversity: String = "",
    val pendingSpecialization: String = "",
    val pendingEmail: String = "",
    val pendingTimestampMs: Long = 0L,
    val hubColorIndex: Int = 0,
    val pendingFcmToken: String? = null
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val AI_CONSENT = booleanPreferencesKey("ai_consent")
        val ANALYTICS_OPT_IN = booleanPreferencesKey("analytics_opt_in")
        val PENDING_DISPLAY_NAME = stringPreferencesKey("pending_display_name")
        val PENDING_ROLE = stringPreferencesKey("pending_role")
        val PENDING_UNIVERSITY = stringPreferencesKey("pending_university")
        val PENDING_SPECIALIZATION = stringPreferencesKey("pending_specialization")
        val PENDING_EMAIL = stringPreferencesKey("pending_email")
        val PENDING_TIMESTAMP_MS = stringPreferencesKey("pending_timestamp_ms")
        val HUB_COLOR_INDEX = intPreferencesKey("hub_color_index")
        val PENDING_FCM_TOKEN = stringPreferencesKey("pending_fcm_token")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data
        .catch { err ->
            if (err is IOException || err is CorruptionException) {
                Log.e(TAG, "DataStore read error; emitting default preferences", err)
                emit(emptyPreferences())
            } else {
                Log.e(TAG, "Unexpected DataStore error; falling back to defaults", err)
                emit(emptyPreferences())
            }
        }
        .map { prefs ->
            AppPreferences(
                language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
                themeMode = ThemeMode.safeValueOf(prefs[Keys.THEME_MODE]),
                biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
                aiConsentGranted = prefs[Keys.AI_CONSENT] ?: false,
                analyticsOptIn = prefs[Keys.ANALYTICS_OPT_IN] ?: false,
                pendingDisplayName = prefs[Keys.PENDING_DISPLAY_NAME] ?: "",
                pendingRole = ProfileType.safeValueOf(prefs[Keys.PENDING_ROLE]),
                pendingUniversity = prefs[Keys.PENDING_UNIVERSITY] ?: "",
                pendingSpecialization = prefs[Keys.PENDING_SPECIALIZATION] ?: "",
                pendingEmail = prefs[Keys.PENDING_EMAIL] ?: "",
                pendingTimestampMs = prefs[Keys.PENDING_TIMESTAMP_MS]?.toLongOrNull() ?: 0L,
                hubColorIndex = (prefs[Keys.HUB_COLOR_INDEX] ?: 0).coerceAtLeast(0),
                pendingFcmToken = prefs[Keys.PENDING_FCM_TOKEN]?.takeIf { it.isNotBlank() }
            )
        }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setAiConsentGranted(granted: Boolean) {
        context.dataStore.edit { it[Keys.AI_CONSENT] = granted }
    }

    suspend fun setAnalyticsOptIn(optIn: Boolean) {
        context.dataStore.edit { it[Keys.ANALYTICS_OPT_IN] = optIn }
    }

    suspend fun setHubColorIndex(index: Int) {
        context.dataStore.edit { it[Keys.HUB_COLOR_INDEX] = index.coerceAtLeast(0) }
    }

    suspend fun setPendingFcmToken(token: String?) {
        context.dataStore.edit { prefs ->
            if (token.isNullOrBlank()) prefs.remove(Keys.PENDING_FCM_TOKEN)
            else prefs[Keys.PENDING_FCM_TOKEN] = token.trim().take(512)
        }
    }

    suspend fun saveRegistrationSetup(
        displayName: String = "",
        role: ProfileType,
        university: String,
        specialization: String,
        email: String = ""
    ) {
        context.dataStore.edit {
            it[Keys.PENDING_DISPLAY_NAME] = displayName.trim().take(80)
            it[Keys.PENDING_ROLE] = role.name
            it[Keys.PENDING_UNIVERSITY] = university.trim()
            it[Keys.PENDING_SPECIALIZATION] = specialization.trim()
            it[Keys.PENDING_EMAIL] = email.trim().lowercase()
            it[Keys.PENDING_TIMESTAMP_MS] = System.currentTimeMillis().toString()
        }
    }

    suspend fun clearPendingRegistrationSetup() {
        context.dataStore.edit {
            it.remove(Keys.PENDING_DISPLAY_NAME)
            it.remove(Keys.PENDING_ROLE)
            it.remove(Keys.PENDING_UNIVERSITY)
            it.remove(Keys.PENDING_SPECIALIZATION)
            it.remove(Keys.PENDING_EMAIL)
            it.remove(Keys.PENDING_TIMESTAMP_MS)
        }
    }
}
