package com.example.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.core.security.FirebaseBootstrap
import com.example.core.security.HashUtils
import com.example.data.local.InnovaDatabase
import com.example.data.local.NotificationEntity
import com.example.data.local.PreferencesManager
import com.example.data.model.NotificationDeepLink
import com.google.firebase.firestore.FieldValue
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

object NotificationHelper {
    const val EXTRA_TARGET_ROUTE = "targetRoute"
    const val EXTRA_CONVERSATION_ID = "conversationId"
    const val EXTRA_VAULT_ID = "vaultId"
    const val EXTRA_CALL_ID = "callId"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelId = context.getString(R.string.default_notification_channel_id)
            val channelName = context.getString(R.string.default_notification_channel_name)
            val channel = NotificationChannel(
                channelId,
                channelName,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Messages, live calls, innovation vault alerts, and verification updates"
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }
    }

    fun parseDeepLink(intent: Intent?): NotificationDeepLink? {
        if (intent == null) return null
        val route = intent.getStringExtra(EXTRA_TARGET_ROUTE)
            ?.takeIf { it.isNotBlank() }
            ?: return null
        val convId = intent.getStringExtra(EXTRA_CONVERSATION_ID)?.takeIf { it.isNotBlank() }
        val vaultId = intent.getStringExtra(EXTRA_VAULT_ID)?.takeIf { it.isNotBlank() }
        val callId = intent.getStringExtra(EXTRA_CALL_ID)?.takeIf { it.isNotBlank() }
        return NotificationDeepLink(
            targetRoute = route,
            conversationId = convId,
            vaultId = vaultId,
            callId = callId
        )
    }

    fun buildLaunchPendingIntent(
        context: Context,
        targetRoute: String,
        conversationId: String?,
        vaultId: String? = null,
        callId: String? = null
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_ROUTE, targetRoute)
            if (!conversationId.isNullOrBlank()) {
                putExtra(EXTRA_CONVERSATION_ID, conversationId)
            }
            if (!vaultId.isNullOrBlank()) {
                putExtra(EXTRA_VAULT_ID, vaultId)
            }
            if (!callId.isNullOrBlank()) {
                putExtra(EXTRA_CALL_ID, callId)
            }
        }
        val requestCode = listOfNotNull(targetRoute, conversationId, vaultId, callId).joinToString(":").hashCode()
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class InnovaMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val cleanToken = token.trim()
        if (cleanToken.length < 10) return

        val prefsManager = PreferencesManager(applicationContext)
        val uid = FirebaseBootstrap.safeCurrentUser()?.uid

        serviceScope.launch {
            if (uid == null) {
                prefsManager.setPendingFcmToken(cleanToken)
                return@launch
            }
            try {
                val databaseId = applicationContext.getString(R.string.firestore_database_id)
                val db = FirebaseBootstrap.safeFirestore(databaseId)
                if (db == null) {
                    prefsManager.setPendingFcmToken(cleanToken)
                    return@launch
                }
                val tokenId = HashUtils.computeSha256(cleanToken).take(32)
                db.collection("users").document(uid)
                    .collection("fcm_tokens").document(tokenId)
                    .set(
                        mapOf(
                            "token" to cleanToken.take(512),
                            "userId" to uid,
                            "platform" to "ANDROID",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .await()
                prefsManager.setPendingFcmToken(null)
            } catch (e: Exception) {
                prefsManager.setPendingFcmToken(cleanToken)
                Log.w("InnovaMessagingService", "Failed to save refreshed FCM token; cached for retry", e)
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        NotificationHelper.ensureNotificationChannel(applicationContext)

        val title = message.notification?.title
            ?: message.data["title"]
            ?: getString(R.string.app_name)
        val body = message.notification?.body
            ?: message.data["body"]
            ?: ""
        val type = message.data["type"] ?: "FCM"
        val targetRoute = message.data[NotificationHelper.EXTRA_TARGET_ROUTE] ?: "home"
        val conversationId = message.data[NotificationHelper.EXTRA_CONVERSATION_ID]
        val vaultId = message.data[NotificationHelper.EXTRA_VAULT_ID]
        val callId = message.data[NotificationHelper.EXTRA_CALL_ID]

        val uid = FirebaseBootstrap.safeCurrentUser()?.uid
        if (uid != null && body.isNotBlank()) {
            val remoteId = message.messageId ?: message.data["notifId"] ?: ""
            val targetId = conversationId ?: vaultId ?: message.data["targetId"] ?: ""
            serviceScope.launch {
                try {
                    val dao = InnovaDatabase.getInstance(applicationContext).notificationDao()
                    if (remoteId.isBlank() || !dao.existsByRemoteId(uid, remoteId)) {
                        dao.insert(
                            NotificationEntity(
                                userId = uid,
                                title = title,
                                body = body,
                                type = type,
                                remoteId = remoteId,
                                targetRoute = targetRoute,
                                targetId = targetId
                            )
                        )
                    }
                } catch (e: Exception) {
                    Log.w("InnovaMessagingService", "Failed storing local notification", e)
                }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val pendingIntent = NotificationHelper.buildLaunchPendingIntent(
            context = applicationContext,
            targetRoute = targetRoute,
            conversationId = conversationId,
            vaultId = vaultId,
            callId = callId
        )

        val channelId = getString(R.string.default_notification_channel_id)
        val builder = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (type == "CALL") {
            builder.setCategory(NotificationCompat.CATEGORY_CALL)
        }

        val notificationId = (System.currentTimeMillis() and 0x7FFFFFFF).toInt()
        NotificationManagerCompat.from(applicationContext).notify(notificationId, builder.build())
    }
}
