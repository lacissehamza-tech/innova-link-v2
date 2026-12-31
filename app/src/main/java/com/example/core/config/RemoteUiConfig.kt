package com.example.core.config

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import com.example.core.i18n.AppLanguage
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI

/**
 * Safe, data-only visual configuration model.
 * Controls ONLY validated colors, feed card ordering, feature badges, and localized labels.
 * Never executes remote code, and strictly rejects any non-HTTPS URLs.
 */
data class RemoteUiConfig(
    val version: Int = 1,
    val primaryBlueHex: String = DEFAULT_PRIMARY_BLUE_HEX,
    val primaryDarkHex: String = DEFAULT_PRIMARY_DARK_HEX,
    val softBlueSurfaceHex: String = DEFAULT_SOFT_BLUE_HEX,
    val accentBlueHex: String = DEFAULT_ACCENT_BLUE_HEX,
    val feedCardOrder: List<String> = DEFAULT_FEED_CARD_ORDER,
    val showStoriesRail: Boolean = true,
    val showVaultBadge: Boolean = true,
    val showVerifiedRing: Boolean = true,
    val showAiShortcut: Boolean = true,
    val entryStatusAr: String = "جاري التحقق من الاتصال...",
    val entryStatusFr: String = "Vérification de la connexion...",
    val entryStatusEn: String = "Checking connection...",
    val heroBadgeAr: String = "موثّق بـ SHA-256",
    val heroBadgeFr: String = "Scellé SHA-256",
    val heroBadgeEn: String = "SHA-256 Verified",
    val composerHintAr: String = "ما الابتكار الذي تعمل عليه اليوم؟",
    val composerHintFr: String = "Quelle innovation préparez-vous aujourd'hui ?",
    val composerHintEn: String = "What innovation are you building today?",
    val infoLinkUrl: String? = null
) {
    fun entryStatusFor(language: AppLanguage): String = when (language) {
        AppLanguage.AR -> entryStatusAr
        AppLanguage.FR -> entryStatusFr
        AppLanguage.EN -> entryStatusEn
    }

    fun heroBadgeFor(language: AppLanguage): String = when (language) {
        AppLanguage.AR -> heroBadgeAr
        AppLanguage.FR -> heroBadgeFr
        AppLanguage.EN -> heroBadgeEn
    }

    fun composerHintFor(language: AppLanguage): String = when (language) {
        AppLanguage.AR -> composerHintAr
        AppLanguage.FR -> composerHintFr
        AppLanguage.EN -> composerHintEn
    }

    companion object {
        const val DEFAULT_PRIMARY_BLUE_HEX = "#2979FF"
        const val DEFAULT_PRIMARY_DARK_HEX = "#0D47C9"
        const val DEFAULT_SOFT_BLUE_HEX = "#0F264A"
        const val DEFAULT_ACCENT_BLUE_HEX = "#00E5FF"

        const val CARD_COMPOSER = "composer"
        const val CARD_STORIES = "stories"
        const val CARD_HERO = "hero"
        const val CARD_STATS = "stats"
        const val CARD_FEED = "feed"

        val ALLOWED_CARD_IDS = setOf(
            CARD_COMPOSER,
            CARD_STORIES,
            CARD_HERO,
            CARD_STATS,
            CARD_FEED
        )

        val DEFAULT_FEED_CARD_ORDER = listOf(
            CARD_COMPOSER,
            CARD_STORIES,
            CARD_HERO,
            CARD_STATS,
            CARD_FEED
        )

        private val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")
        private const val MAX_LABEL_LENGTH = 80
        private const val MAX_URL_LENGTH = 256

        fun default(): RemoteUiConfig = RemoteUiConfig()

        fun isValidHexColor(value: String?): Boolean {
            return !value.isNullOrBlank() && HEX_COLOR_REGEX.matches(value.trim())
        }

        fun isSafeHttpsUrl(value: String?): Boolean {
            if (value.isNullOrBlank()) return false
            val trimmed = value.trim()
            if (trimmed.length > MAX_URL_LENGTH) return false
            return runCatching {
                val uri = URI(trimmed)
                uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
            }.getOrDefault(false)
        }

        private fun sanitizeLabel(raw: String?, fallback: String): String {
            if (raw.isNullOrBlank()) return fallback
            val cleaned = raw
                .replace(Regex("[\\u0000-\\u001F\\u007F]"), " ")
                .replace(Regex("<[^>]*>"), "")
                .trim()
            return if (cleaned.isEmpty()) fallback else cleaned.take(MAX_LABEL_LENGTH)
        }

        fun parseSafeJson(rawJson: String?): RemoteUiConfig {
            if (rawJson.isNullOrBlank()) return default()
            return runCatching {
                val obj = JSONObject(rawJson)
                val fallback = default()

                val primaryBlue = obj.optString("primaryBlueHex", "").trim()
                    .takeIf { isValidHexColor(it) } ?: fallback.primaryBlueHex
                val primaryDark = obj.optString("primaryDarkHex", "").trim()
                    .takeIf { isValidHexColor(it) } ?: fallback.primaryDarkHex
                val softBlue = obj.optString("softBlueSurfaceHex", "").trim()
                    .takeIf { isValidHexColor(it) } ?: fallback.softBlueSurfaceHex
                val accentBlue = obj.optString("accentBlueHex", "").trim()
                    .takeIf { isValidHexColor(it) } ?: fallback.accentBlueHex

                val orderArray: JSONArray? = obj.optJSONArray("feedCardOrder")
                val parsedOrder = mutableListOf<String>()
                if (orderArray != null) {
                    for (i in 0 until orderArray.length()) {
                        val candidate = orderArray.optString(i, "").trim().lowercase()
                        if (candidate in ALLOWED_CARD_IDS && candidate !in parsedOrder) {
                            parsedOrder.add(candidate)
                        }
                    }
                }
                // Always guarantee core feed card order completeness.
                val finalOrder = if (parsedOrder.isEmpty()) {
                    fallback.feedCardOrder
                } else {
                    DEFAULT_FEED_CARD_ORDER.forEach { required ->
                        if (required !in parsedOrder) parsedOrder.add(required)
                    }
                    parsedOrder
                }

                val safeUrl = obj.optString("infoLinkUrl", "").trim()
                    .takeIf { isSafeHttpsUrl(it) }

                RemoteUiConfig(
                    version = obj.optInt("version", 1).coerceIn(1, 999),
                    primaryBlueHex = primaryBlue.uppercase(),
                    primaryDarkHex = primaryDark.uppercase(),
                    softBlueSurfaceHex = softBlue.uppercase(),
                    accentBlueHex = accentBlue.uppercase(),
                    feedCardOrder = finalOrder,
                    showStoriesRail = obj.optBoolean("showStoriesRail", fallback.showStoriesRail),
                    showVaultBadge = obj.optBoolean("showVaultBadge", fallback.showVaultBadge),
                    showVerifiedRing = obj.optBoolean("showVerifiedRing", fallback.showVerifiedRing),
                    showAiShortcut = obj.optBoolean("showAiShortcut", fallback.showAiShortcut),
                    entryStatusAr = sanitizeLabel(obj.optString("entryStatusAr", ""), fallback.entryStatusAr),
                    entryStatusFr = sanitizeLabel(obj.optString("entryStatusFr", ""), fallback.entryStatusFr),
                    entryStatusEn = sanitizeLabel(obj.optString("entryStatusEn", ""), fallback.entryStatusEn),
                    heroBadgeAr = sanitizeLabel(obj.optString("heroBadgeAr", ""), fallback.heroBadgeAr),
                    heroBadgeFr = sanitizeLabel(obj.optString("heroBadgeFr", ""), fallback.heroBadgeFr),
                    heroBadgeEn = sanitizeLabel(obj.optString("heroBadgeEn", ""), fallback.heroBadgeEn),
                    composerHintAr = sanitizeLabel(obj.optString("composerHintAr", ""), fallback.composerHintAr),
                    composerHintFr = sanitizeLabel(obj.optString("composerHintFr", ""), fallback.composerHintFr),
                    composerHintEn = sanitizeLabel(obj.optString("composerHintEn", ""), fallback.composerHintEn),
                    infoLinkUrl = safeUrl
                )
            }.getOrDefault(default())
        }

        fun toJsonString(config: RemoteUiConfig): String {
            return JSONObject().apply {
                put("version", config.version)
                put("primaryBlueHex", config.primaryBlueHex)
                put("primaryDarkHex", config.primaryDarkHex)
                put("softBlueSurfaceHex", config.softBlueSurfaceHex)
                put("accentBlueHex", config.accentBlueHex)
                put("feedCardOrder", JSONArray(config.feedCardOrder))
                put("showStoriesRail", config.showStoriesRail)
                put("showVaultBadge", config.showVaultBadge)
                put("showVerifiedRing", config.showVerifiedRing)
                put("showAiShortcut", config.showAiShortcut)
                put("entryStatusAr", config.entryStatusAr)
                put("entryStatusFr", config.entryStatusFr)
                put("entryStatusEn", config.entryStatusEn)
                put("heroBadgeAr", config.heroBadgeAr)
                put("heroBadgeFr", config.heroBadgeFr)
                put("heroBadgeEn", config.heroBadgeEn)
                put("composerHintAr", config.composerHintAr)
                put("composerHintFr", config.composerHintFr)
                put("composerHintEn", config.composerHintEn)
                if (config.infoLinkUrl != null && isSafeHttpsUrl(config.infoLinkUrl)) {
                    put("infoLinkUrl", config.infoLinkUrl)
                }
            }.toString()
        }
    }
}

/**
 * Cache-First repository with bundled fallback for RemoteUiConfig.
 * Stores validated JSON only; never blocks startup or executes remote scripts.
 */
object RemoteUiConfigRepository {
    private const val PREFS_NAME = "innova_remote_ui_config"
    private const val KEY_JSON = "config_json"
    private const val KEY_UPDATED_AT = "updated_at_ms"
    private const val CACHE_TTL_MS = 6L * 60L * 60L * 1000L // 6 hours

    @Volatile
    private var cachedInMemory: RemoteUiConfig? = null

    fun loadCachedOrFallback(context: Context): RemoteUiConfig {
        cachedInMemory?.let { return it }
        val loaded = runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_JSON, null)
            RemoteUiConfig.parseSafeJson(raw)
        }.getOrDefault(RemoteUiConfig.default())
        cachedInMemory = loaded
        return loaded
    }

    fun isCacheStale(context: Context, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val updatedAt = prefs.getLong(KEY_UPDATED_AT, 0L)
            updatedAt <= 0L || (nowMillis - updatedAt) > CACHE_TTL_MS
        }.getOrDefault(true)
    }

    fun saveRemoteJsonSafely(
        context: Context,
        rawJson: String,
        nowMillis: Long = System.currentTimeMillis()
    ): RemoteUiConfig {
        val validated = RemoteUiConfig.parseSafeJson(rawJson)
        val sanitizedJson = RemoteUiConfig.toJsonString(validated)
        runCatching {
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_JSON, sanitizedJson)
                .putLong(KEY_UPDATED_AT, nowMillis)
                .apply()
        }
        cachedInMemory = validated
        return validated
    }
}

val LocalRemoteUiConfig = compositionLocalOf { RemoteUiConfig.default() }
