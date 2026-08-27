package com.smitg.translateapp.overlay

import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.ServiceCompat
import com.smitg.translateapp.core.OverlayWindowPolicy
import com.smitg.translateapp.crash.CrashReporter

/**
 * Crash-safe attach/detach for [ScreenTranslateOverlay] on real phones.
 *
 * Android 15+ (targetSdk 35) throws [android.app.ForegroundServiceStartNotAllowedException]
 * if [Service.startForeground] runs while the app holds SYSTEM_ALERT_WINDOW but
 * does not yet have a visible overlay window. Always [addView] first, then
 * promote the service.
 */
object OverlayAttachGuard {
    private const val TAG = "OverlayAttachGuard"

    fun canAttach(context: Context): Boolean {
        return OverlayWindowPolicy.canAttachOverlay(Settings.canDrawOverlays(context))
    }

    fun layoutParams(context: Context, focusable: Boolean = false): WindowManager.LayoutParams {
        val density = context.resources.displayMetrics.density
        val flags = if (focusable) {
            OverlayWindowPolicy.overlayFlagsFocusable(Build.VERSION.SDK_INT)
        } else {
            OverlayWindowPolicy.overlayFlags(Build.VERSION.SDK_INT)
        }
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (16 * density).toInt()
            y = (120 * density).toInt()
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN
        }
    }

    fun startSafely(context: Context): Boolean {
        if (!canAttach(context)) {
            Log.w(TAG, "Refusing to start overlay: draw-over-apps permission missing")
            CrashReporter.trace(context, "start refused: overlay permission missing")
            return false
        }
        return try {
            // Regular startService from a visible activity. Do NOT use
            // startForegroundService: Android 15 requires a visible overlay
            // before startForeground, and a failed startForeground after
            // startForegroundService still kills the app 5s later.
            context.startService(Intent(context, OverlayService::class.java))
            CrashReporter.trace(context, "startService issued")
            true
        } catch (t: Throwable) {
            Log.e(TAG, "startService failed", t)
            CrashReporter.record(context, t)
            CrashReporter.trace(context, "startService failed: ${t.javaClass.simpleName}: ${t.message}")
            false
        }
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
            CrashReporter.trace(context, "addView skipped: overlay permission missing")
            return false
        }
        if (overlay.parent != null) return true
        return try {
            windowManager.addView(overlay, params)
            CrashReporter.trace(context, "addView ok")
            true
        } catch (first: Throwable) {
            CrashReporter.trace(context, "addView failed: ${first.javaClass.simpleName}: ${first.message}")
            Log.e(TAG, "addView failed, retrying with minimal flags", first)
            params.flags = OverlayWindowPolicy.overlayFlags(Build.VERSION.SDK_INT)
            try {
                windowManager.addView(overlay, params)
                CrashReporter.trace(context, "addView retry ok")
                true
            } catch (second: Throwable) {
                Log.e(TAG, "addView retry failed", second)
                CrashReporter.record(context, second)
                CrashReporter.trace(context, "addView retry failed: ${second.javaClass.simpleName}: ${second.message}")
                false
            }
        }
    }

    fun removeViewSafely(windowManager: WindowManager?, overlay: ScreenTranslateOverlay?) {
        if (windowManager == null || overlay == null) return
        try {
            if (overlay.parent != null) {
                windowManager.removeViewImmediate(overlay)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "removeView failed (already detached?)", t)
        }
    }

    fun promoteForeground(service: OverlayService, notificationId: Int, notification: android.app.Notification): Boolean {
        val types = mutableListOf<Int>()
        if (OverlayWindowPolicy.requiresForegroundServiceType(Build.VERSION.SDK_INT)) {
            types += ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            types += ServiceInfo.FOREGROUND_SERVICE_TYPE_MANIFEST
        }
        types += 0
        for (type in types) {
            try {
                ServiceCompat.startForeground(service, notificationId, notification, type)
                CrashReporter.trace(service, "startForeground ok type=$type")
                return true
            } catch (t: Throwable) {
                Log.e(TAG, "startForeground type=$type failed", t)
                CrashReporter.trace(service, "startForeground type=$type failed: ${t.javaClass.simpleName}: ${t.message}")
            }
        }
        try {
            service.startForeground(notificationId, notification)
            CrashReporter.trace(service, "startForeground(legacy) ok")
            return true
        } catch (t: Throwable) {
            CrashReporter.record(service, t)
            CrashReporter.trace(service, "startForeground(legacy) failed: ${t.javaClass.simpleName}: ${t.message}")
            return false
        }
    }
}
