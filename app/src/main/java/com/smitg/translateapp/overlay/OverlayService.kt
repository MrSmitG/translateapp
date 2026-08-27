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

    private lateinit var windowManager: WindowManager
    private var overlay: ScreenTranslateOverlay? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private var foregroundStarted = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        // Must promote to foreground immediately. Delaying this is the
        // ForegroundServiceDidNotStartInTimeException that shows as
        // "app keeps stopping".
        ensureForeground()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        ensureForeground()
        if (!OverlayAttachGuard.canAttach(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        attachOverlay()
        return START_STICKY
    }

    override fun onDestroy() {
        OverlayAttachGuard.removeViewSafely(windowManager, overlay)
        overlay = null
        super.onDestroy()
    }

    private fun attachOverlay() {
        try {
            if (overlay == null) {
                // Service context is unthemed. Inflating Material layouts
                // without a theme throws InflateException and looks like
                // "app keeps stopping" as soon as the overlay starts.
                val themed = android.view.ContextThemeWrapper(
                    this,
                    R.style.Theme_ScreenTranslateOverlay
                )
                overlay = ScreenTranslateOverlay(themed) { dx, dy ->
                    val params = overlayParams ?: return@ScreenTranslateOverlay
                    params.x += dx
                    params.y += dy
                    val view = overlay ?: return@ScreenTranslateOverlay
                    try {
                        windowManager.updateViewLayout(view, params)
                    } catch (t: Throwable) {
                        CrashReporter.record(this, t)
                    }
                }
            }
            val view = overlay ?: return
            if (overlayParams == null) {
                overlayParams = OverlayAttachGuard.layoutParams(this)
            }
            val attached = OverlayAttachGuard.addViewSafely(this, windowManager, view, overlayParams!!)
            if (!attached) {
                stopSelf()
            }
        } catch (t: Throwable) {
            CrashReporter.record(this, t)
            stopSelf()
        }
    }

    private fun ensureForeground() {
        if (foregroundStarted) return
        createChannel()
        val notification = buildNotification()
        OverlayAttachGuard.promoteForeground(this, NOTIFICATION_ID, notification)
        foregroundStarted = true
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
            .setSmallIcon(R.drawable.ic_translate)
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
    }
}
