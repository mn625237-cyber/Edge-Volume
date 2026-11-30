
package com.edgevolume.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.content.Context
import android.content.pm.ServiceInfo

class EdgeVolumeService : Service() {

    companion object {
        const val ACTION_START = "com.edgevolume.app.START"
        const val ACTION_STOP = "com.edgevolume.app.STOP"

        private const val CHANNEL_ID = "edge_volume_service"
        private const val NOTIFICATION_ID = 701
    }

    private lateinit var windowManager: WindowManager
    private lateinit var audioManager: AudioManager

    private var handleView: EdgeHandleView? = null

    override fun onCreate() {
        super.onCreate()

        windowManager =
            getSystemService(Context.WINDOW_SERVICE) as WindowManager

        audioManager =
            getSystemService(Context.AUDIO_SERVICE) as AudioManager

        createNotificationChannel()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        when (intent?.action) {
            ACTION_STOP -> {
                removeHandle()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_START, null -> {
                if (!Settings.canDrawOverlays(this)) {
                    stopSelf()
                    return START_NOT_STICKY
                }

                startAsForegroundService()

                if (handleView == null) {
                    showHandle()
                }
            }
        }

        return START_STICKY
    }

    private fun startAsForegroundService() {
        val notification = buildNotification()

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Edge Volume",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "إشعار تشغيل مقبض التحكم بالصوت"
                setShowBadge(false)
            }

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val builder =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(this, CHANNEL_ID)
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(this)
            }

        return builder
            .setContentTitle("Edge Volume يعمل")
            .setContentText("اسحب المقبض الجانبي للتحكم في صوت الوسائط")
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .setOngoing(true)
            .build()
    }

    private fun showHandle() {
        val edge = EdgeVolumePrefs.getEdge(this)

        val handleWidth = dp(30)
        val handleHeight = dp(150)

        // إبعاد المقبض عن حافة الشاشة لتقليل تعارضه مع الرجوع.
        val inset = dp(28)

        val gravity =
            if (edge == EdgeVolumePrefs.EDGE_LEFT) {
                Gravity.START or Gravity.CENTER_VERTICAL
            } else {
                Gravity.END or Gravity.CENTER_VERTICAL
            }

        val params = WindowManager.LayoutParams(
            handleWidth,
            handleHeight,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            this.gravity = gravity
            x = inset
            y = 0
        }

        val view = EdgeHandleView(this, audioManager)

        try {
            windowManager.addView(view, params)
            handleView = view
        } catch (_: Exception) {
            handleView = null
            stopSelf()
        }
    }

    private fun removeHandle() {
        handleView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (_: Exception) {
            }
        }

        handleView = null
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    override fun onDestroy() {
        removeHandle()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
