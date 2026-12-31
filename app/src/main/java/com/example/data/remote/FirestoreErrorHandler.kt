package com.example.data.remote

import android.util.Log
import com.example.core.i18n.AppLanguage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

enum class FirestoreErrorCategory(val code: String, val isRetryable: Boolean) {
    OFFLINE("OFFLINE", true),
    UNAVAILABLE("UNAVAILABLE", true),
    PERMISSION_DENIED("PERMISSION_DENIED", false),
    NOT_FOUND("NOT_FOUND", false),
    APP_CHECK("APP_CHECK", false),
    DEADLINE_EXCEEDED("DEADLINE_EXCEEDED", true),
    UNAUTHENTICATED("UNAUTHENTICATED", false),
    UNKNOWN("UNKNOWN", true)
}

data class ClassifiedFirestoreError(
    val category: FirestoreErrorCategory,
    val operationType: OperationType,
    val collectionScope: String,
    val firestoreCode: String,
    val shouldFallbackToCache: Boolean
) {
    fun localizedMessage(language: AppLanguage): String = when (category) {
        FirestoreErrorCategory.OFFLINE,
        FirestoreErrorCategory.UNAVAILABLE -> when (language) {
            AppLanguage.AR -> "لا يوجد اتصال بالسحابة حالياً؛ يتم عرض البيانات المحفوظة محلياً."
            AppLanguage.FR -> "Connexion au cloud indisponible ; affichage des données locales."
            AppLanguage.EN -> "Cloud connection unavailable; showing locally cached data."
        }
        FirestoreErrorCategory.PERMISSION_DENIED -> when (language) {
            AppLanguage.AR -> "صلاحيات الوصول غير كافية لهذا الإجراء."
            AppLanguage.FR -> "Autorisations insuffisantes pour cette opération."
            AppLanguage.EN -> "Insufficient permissions for this action."
        }
        FirestoreErrorCategory.NOT_FOUND -> when (language) {
            AppLanguage.AR -> "المورد المطلوب أو قاعدة البيانات غير موجودة."
            AppLanguage.FR -> "La ressource ou la base de données demandée est introuvable."
            AppLanguage.EN -> "Requested resource or database was not found."
        }
        FirestoreErrorCategory.APP_CHECK -> when (language) {
            AppLanguage.AR -> "تعذّر التحقق الأمني للتطبيق (App Check). تحقّق من رمز الجهاز."
            AppLanguage.FR -> "Échec de la vérification de sécurité App Check."
            AppLanguage.EN -> "App security verification (App Check) failed."
        }
        FirestoreErrorCategory.DEADLINE_EXCEEDED -> when (language) {
            AppLanguage.AR -> "انتهت مهلة الاتصال بالشبكة. يرجى المحاولة مجدداً."
            AppLanguage.FR -> "Délai réseau dépassé. Veuillez réessayer."
            AppLanguage.EN -> "Network timeout reached. Please try again."
        }
        FirestoreErrorCategory.UNAUTHENTICATED -> when (language) {
            AppLanguage.AR -> "انتهت الجلسة. يرجى تسجيل الدخول مرة أخرى."
            AppLanguage.FR -> "Session expirée. Veuillez vous reconnecter."
            AppLanguage.EN -> "Session expired. Please sign in again."
        }
        FirestoreErrorCategory.UNKNOWN -> when (language) {
            AppLanguage.AR -> "تعذّرت المزامنة مؤقتاً. سيتم إعادة المحاولة."
            AppLanguage.FR -> "Synchronisation temporairement indisponible."
            AppLanguage.EN -> "Sync temporarily unavailable. Retrying shortly."
        }
    }
}

object FirestoreErrorClassifier {

    /**
     * Extracts only the top-level collection name to avoid leaking document IDs or PII in logs.
     */
    fun sanitizePathScope(path: String?): String {
        if (path.isNullOrBlank()) return "root"
        val firstSegment = path.trim().trimStart('/').substringBefore('/')
        return firstSegment.replace(Regex("[^a-zA-Z0-9_-]"), "").take(40).ifBlank { "root" }
    }

    fun classify(
        exception: Throwable,
        operationType: OperationType,
        path: String? = null
    ): ClassifiedFirestoreError {
        val causes = generateSequence(exception) { it.cause }.toList()
        val firestoreException = causes.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        val rootError = firestoreException
            ?: causes.firstOrNull { it !is CancellationException }
            ?: exception

        val rawMessage = (rootError.message ?: rootError.toString()).lowercase()
        val fsCode = firestoreException?.code?.name ?: rootError::class.java.simpleName

        val category = when {
            isAppCheckError(rawMessage) -> FirestoreErrorCategory.APP_CHECK
            firestoreException?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                FirestoreErrorCategory.PERMISSION_DENIED
            firestoreException?.code == FirebaseFirestoreException.Code.NOT_FOUND ->
                FirestoreErrorCategory.NOT_FOUND
            firestoreException?.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ||
                causes.any { it is SocketTimeoutException } ->
                FirestoreErrorCategory.DEADLINE_EXCEEDED
            firestoreException?.code == FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                FirestoreErrorCategory.UNAUTHENTICATED
            firestoreException?.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                rawMessage.contains("client is offline") ||
                rawMessage.contains("offline") ||
                causes.any { it is UnknownHostException || it is ConnectException } ->
                FirestoreErrorCategory.OFFLINE
            rawMessage.contains("permission_denied") || rawMessage.contains("missing or insufficient permissions") ->
                FirestoreErrorCategory.PERMISSION_DENIED
            rawMessage.contains("not_found") || rawMessage.contains("does not exist") ->
                FirestoreErrorCategory.NOT_FOUND
            rawMessage.contains("deadline") || rawMessage.contains("timeout") ->
                FirestoreErrorCategory.DEADLINE_EXCEEDED
            rawMessage.contains("unauthenticated") ->
                FirestoreErrorCategory.UNAUTHENTICATED
            rawMessage.contains("unavailable") || rawMessage.contains("unable to resolve host") ->
                FirestoreErrorCategory.UNAVAILABLE
            else -> FirestoreErrorCategory.UNKNOWN
        }

        val fallbackToCache = category in setOf(
            FirestoreErrorCategory.OFFLINE,
            FirestoreErrorCategory.UNAVAILABLE,
            FirestoreErrorCategory.DEADLINE_EXCEEDED
        )

        return ClassifiedFirestoreError(
            category = category,
            operationType = operationType,
            collectionScope = sanitizePathScope(path),
            firestoreCode = fsCode,
            shouldFallbackToCache = fallbackToCache
        )
    }

    private fun isAppCheckError(lowerMessage: String): Boolean {
        return lowerMessage.contains("appcheck") ||
            lowerMessage.contains("app check") ||
            lowerMessage.contains("attestation") ||
            lowerMessage.contains("recaptcha") && lowerMessage.contains("token")
    }
}

/**
 * Logs strictly non-PII diagnostic metadata (no userId, no email, no providerInfo).
 */
fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val classified = FirestoreErrorClassifier.classify(exception, operationType, path)
    val safeJson = JSONObject().apply {
        put("category", classified.category.code)
        put("code", classified.firestoreCode)
        put("operationType", classified.operationType.value)
        put("scope", classified.collectionScope)
        put("retryable", classified.category.isRetryable)
    }.toString()
    runCatching { Log.e("FirestoreError", safeJson) }
    return safeJson
}
