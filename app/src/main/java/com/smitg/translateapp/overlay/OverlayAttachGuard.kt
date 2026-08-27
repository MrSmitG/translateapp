package com.smitg.translateapp.overlay

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.smitg.translateapp.core.OverlayWindowPolicy
import com.smitg.translateapp.crash.CrashReporter

/**
 * Crash-safe attach/detach for [ScreenTranslateOverlay].
 *
 * Root cause of "app keeps stopping" in overlay translators:
 * 1. [WindowManager.addView] without overlay permission → BadTokenException
 * 2. Android 15+ rejecting FLAG_LAYOUT_NO_LIMITS / FLAG_LAYOUT_IN_SCREEN
 * 3. Foreground service started without calling startForeground() immediately
 */
object OverlayAttachGuard {
    private const val TAG = "OverlayAttachGuard"

    fun canAttach(context: Context): Boolean {
        return OverlayWindowPolicy.canAttachOverlay(Settings.canDrawOverlays(context))
    }

    fun layoutParams(context: Context): WindowManager.LayoutParams {
        val density = context.resources.displayMetrics.density
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            OverlayWindowPolicy.overlayFlags(Build.VERSION.SDK_INT),
            android.graphics.PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (16 * density).toInt()
            y = (120 * density).toInt()
        }
    }

    fun startSafely(context: Context): Boolean {
        if (!canAttach(context)) {
            Log.w(TAG, "Refusing to start overlay: draw-over-apps permission missing")
            return false
        }
        val intent = Intent(context, OverlayService::class.java)
        ContextCompat.startForegroundService(context, intent)
        return true
    }

    fun stop(context: Context) {
        context.stopService(Intent(context, OverlayService::class.java))
    }

    fun addViewSafely(
        context: Context,
        windowManager: WindowManager,
        overlay: ScreenTranslateOverlay,
        params: WindowManager.LayoutParams
    ): Boolean {
        if (!canAttach(context)) {
            Log.w(TAG, "Skip addView: overlay permission not granted")
            return false
        }
        if (overlay.parent != null) return true
        return try {
            windowManager.addView(overlay, params)
            true
        } catch (t: Throwable) {
            Log.e(TAG, "addView failed", t)
            CrashReporter.record(context, t)
            false
        }
    }

    fun removeViewSafely(windowManager: WindowManager, overlay: ScreenTranslateOverlay?) {
        if (overlay == null) return
        try {
            if (overlay.parent != null) {
                windowManager.removeViewImmediate(overlay)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "removeView failed (already detached?)", t)
        }
    }

    fun promoteForeground(service: OverlayService, notificationId: Int, notification: android.app.Notification) {
        val type = if (OverlayWindowPolicy.requiresForegroundServiceType(Build.VERSION.SDK_INT)) {
            android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(service, notificationId, notification, type)
    }
}
