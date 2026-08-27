package com.smitg.translateapp.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.smitg.translateapp.MainActivity
import com.smitg.translateapp.R
import com.smitg.translateapp.crash.CrashReporter

class OverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var overlay: ScreenTranslateOverlay? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private var foregroundStarted = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = true
        CrashReporter.resetTrace(this)
        CrashReporter.trace(this, "OverlayService.onCreate")
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        // Do not call startForeground here. Android 15 requires a visible
        // TYPE_APPLICATION_OVERLAY window first when SYSTEM_ALERT_WINDOW is held.
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        CrashReporter.trace(this, "onStartCommand action=${intent?.action}")
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!OverlayAttachGuard.canAttach(this)) {
            CrashReporter.trace(this, "missing overlay permission, stopping")
            stopSelf()
            return START_NOT_STICKY
        }
        val attached = attachOverlay()
        if (attached) {
            ensureForeground()
        } else {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        CrashReporter.trace(this, "onDestroy")
        OverlayAttachGuard.removeViewSafely(windowManager, overlay)
        overlay = null
        running = false
        super.onDestroy()
    }

    private fun attachOverlay(): Boolean {
        return try {
            val wm = windowManager ?: return false
            if (overlay == null) {
                overlay = ScreenTranslateOverlay(
                    context = this,
                    onDrag = { dx, dy ->
                        val params = overlayParams ?: return@ScreenTranslateOverlay
                        params.x += dx
                        params.y += dy
                        val view = overlay ?: return@ScreenTranslateOverlay
                        try {
                            wm.updateViewLayout(view, params)
                        } catch (t: Throwable) {
                            CrashReporter.record(this, t)
                        }
                    },
                    onExpandedChanged = { expanded ->
                        val params = overlayParams ?: return@ScreenTranslateOverlay
                        val view = overlay ?: return@ScreenTranslateOverlay
                        params.flags = if (expanded) {
                            com.smitg.translateapp.core.OverlayWindowPolicy.overlayFlagsFocusable(
                                android.os.Build.VERSION.SDK_INT
                            )
                        } else {
                            com.smitg.translateapp.core.OverlayWindowPolicy.overlayFlags(
                                android.os.Build.VERSION.SDK_INT
                            )
                        }
                        try {
                            wm.updateViewLayout(view, params)
                        } catch (t: Throwable) {
                            CrashReporter.trace(this, "updateViewLayout flags failed: ${t.message}")
                        }
                    }
                )
            }
            val view = overlay ?: return false
            if (overlayParams == null) {
                overlayParams = OverlayAttachGuard.layoutParams(this)
            }
            OverlayAttachGuard.addViewSafely(this, wm, view, overlayParams!!)
        } catch (t: Throwable) {
            CrashReporter.record(this, t)
            CrashReporter.trace(this, "attachOverlay crashed: ${t.javaClass.simpleName}: ${t.message}")
            false
        }
    }

    private fun ensureForeground() {
        if (foregroundStarted) return
        try {
            createChannel()
            val notification = buildNotification()
            foregroundStarted = OverlayAttachGuard.promoteForeground(this, NOTIFICATION_ID, notification)
            if (!foregroundStarted) {
                // Overlay is already visible. Stay running as a normal service
                // rather than crashing the process.
                CrashReporter.trace(this, "FGS promote failed; overlay kept without FGS")
            }
        } catch (t: Throwable) {
            CrashReporter.record(this, t)
            CrashReporter.trace(this, "ensureForeground crashed: ${t.javaClass.simpleName}: ${t.message}")
        }
    }

    private fun createChannel() {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.overlay_notification_channel),
            NotificationManager.IMPORTANCE_LOW
        )
        channel.setShowBadge(false)
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this,
            1,
            Intent(this, OverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_overlay)
            .setContentTitle(getString(R.string.overlay_notification_title))
            .setContentText(getString(R.string.overlay_notification_text))
            .setContentIntent(openApp)
            .setOngoing(true)
            .addAction(0, getString(R.string.stop_overlay), stop)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "overlay"
        const val NOTIFICATION_ID = 42
        const val ACTION_STOP = "com.smitg.translateapp.STOP_OVERLAY"

        @Volatile
        var running: Boolean = false
            private set
    }
}
