package com.example

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.notifications.NotificationHelper
import com.example.core.security.FirebaseBootstrap
import com.example.data.model.NotificationDeepLink
import com.example.ui.screens.InnovaLinkRootApp
import kotlinx.coroutines.flow.MutableStateFlow

private const val TAG = "MainActivity"

class MainActivity : FragmentActivity() {

    private val pendingDeepLink = MutableStateFlow<NotificationDeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.i(TAG, "onCreate start (SDK_INT=${Build.VERSION.SDK_INT})")

        // STEP 1: Safe Firebase/AppCheck bootstrap — failures never crash or stall startup
        val health = FirebaseBootstrap.initialize(this, intent)
        Log.i(TAG, "FirebaseBootstrap result: ready=${health.isFirebaseReady}, err=${health.errorMessage}")

        runCatching { NotificationHelper.ensureNotificationChannel(this) }
            .onFailure { Log.w(TAG, "Notification channel setup failed", it) }

        pendingDeepLink.value = runCatching { NotificationHelper.parseDeepLink(intent) }
            .onFailure { Log.w(TAG, "Deep link parsing failed", it) }
            .getOrNull()

        // STEP 2: Enable Edge-to-Edge and render INNOVA LINK
        runCatching { enableEdgeToEdge() }
            .onFailure { Log.w(TAG, "enableEdgeToEdge warning", it) }

        setContent {
            val deepLink = pendingDeepLink.collectAsStateWithLifecycle().value
            InnovaLinkRootApp(
                deepLink = deepLink,
                onConsumeDeepLink = { pendingDeepLink.value = null }
            )
        }
        Log.i(TAG, "onCreate setContent completed")
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        runCatching { NotificationHelper.parseDeepLink(intent) }
            .onFailure { Log.w(TAG, "onNewIntent deep link parsing failed", it) }
            .getOrNull()
            ?.let { link ->
                pendingDeepLink.value = link
            }
    }
}
