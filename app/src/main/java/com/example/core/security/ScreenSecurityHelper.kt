package com.example.core.security

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.Window
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import java.util.WeakHashMap

private object SecureWindowRegistry {
    private val refCounts = WeakHashMap<Window, Int>()
    private val hadSecureInitially = WeakHashMap<Window, Boolean>()

    @Synchronized
    fun acquire(window: Window?) {
        if (window == null) return
        val currentCount = refCounts[window] ?: 0
        if (currentCount == 0) {
            val alreadySecure =
                (window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
            hadSecureInitially[window] = alreadySecure
            if (!alreadySecure) {
                window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
        refCounts[window] = currentCount + 1
    }

    @Synchronized
    fun release(window: Window?) {
        if (window == null) return
        val currentCount = refCounts[window] ?: return
        val nextCount = currentCount - 1
        if (nextCount <= 0) {
            refCounts.remove(window)
            val wasOriginallySecure = hadSecureInitially.remove(window) ?: false
            if (!wasOriginallySecure) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        } else {
            refCounts[window] = nextCount
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Enables [WindowManager.LayoutParams.FLAG_SECURE] on both the host Activity window and any
 * enclosing [DialogWindowProvider] (e.g., Compose ModalBottomSheet) while viewing confidential
 * Innovation Vault details, blocking screenshots and screen recording.
 */
@Composable
fun ConfidentialScreenEffect(enabled: Boolean = true) {
    val context = LocalContext.current
    val view = LocalView.current

    DisposableEffect(enabled, context, view) {
        if (!enabled) {
            onDispose { }
        } else {
            val activityWindow = context.findActivity()?.window
            val dialogWindow = (view.parent as? DialogWindowProvider)?.window
            SecureWindowRegistry.acquire(activityWindow)
            if (dialogWindow != null && dialogWindow !== activityWindow) {
                SecureWindowRegistry.acquire(dialogWindow)
            }
            onDispose {
                if (dialogWindow != null && dialogWindow !== activityWindow) {
                    SecureWindowRegistry.release(dialogWindow)
                }
                SecureWindowRegistry.release(activityWindow)
            }
        }
    }
}
