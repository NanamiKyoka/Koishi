package com.nanami.koishi.feature.tools.web_share

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.nanami.koishi.MainActivity
import com.nanami.koishi.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class WebShareForegroundService : Service(), KoinComponent {

    private val engine by inject<WebShareEngine>()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var started = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        serviceScope.launch {
            engine.uiState.collect { state ->
                if (!started) return@collect
                if (!state.isRunning && !state.isTransitioning) {
                    stopAndClearNotification()
                } else if (state.isRunning) {
                    getSystemService(NotificationManager::class.java)
                        ?.notify(NOTIFICATION_ID, buildNotification(state))
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            engine.onEvent(WebShareUiEvent.OnToggleServer(false))
            stopAndClearNotification()
            return START_NOT_STICKY
        }
        val state = engine.uiState.value
        val startedAsForeground = intent?.getBooleanExtra(EXTRA_STARTED_AS_FOREGROUND, false) == true
        if (!state.isRunning && !state.isTransitioning) {
            started = false
            if (startedAsForeground) {
                startForeground(NOTIFICATION_ID, buildNotification(state))
            }
            stopAndClearNotification()
        } else {
            startForeground(NOTIFICATION_ID, buildNotification(state))
            started = true
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        started = false
        serviceScope.cancel()
        stopForeground(STOP_FOREGROUND_REMOVE)
        getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
        super.onDestroy()
    }

    private fun stopAndClearNotification() {
        started = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
        stopSelf()
    }

    private fun buildNotification(state: WebShareUiState): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager?.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.web_share_title),
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        }
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = Intent(this, WebShareForegroundService::class.java)
            .setAction(ACTION_STOP)
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val activeUpload = state.activeUploads.firstOrNull()
        val contentText = when {
            activeUpload != null -> {
                val pct = (activeUpload.progress * 100f).toInt().coerceIn(0, 100)
                getString(R.string.web_share_notification_uploading, activeUpload.fileName, pct)
            }
            state.primaryUrl != null -> getString(R.string.web_share_notification_running, state.primaryUrl)
            else -> getString(R.string.web_share_notification_starting)
        }
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.web_share_title))
            .setContentText(contentText)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentIntent)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                getString(R.string.web_share_stop_service),
                stopPendingIntent
            )
        if (activeUpload != null && activeUpload.totalBytes > 0L) {
            val pct = (activeUpload.progress * 100f).toInt().coerceIn(0, 100)
            builder.setProgress(100, pct, false)
        } else {
            builder.setProgress(0, 0, false)
        }
        return builder.build()
    }

    companion object {
        private const val CHANNEL_ID = "web_share_service"
        private const val NOTIFICATION_ID = 1002
        private const val ACTION_STOP = "com.nanami.koishi.web_share.STOP"
        private const val EXTRA_STARTED_AS_FOREGROUND = "started_as_foreground"

        fun start(context: Context) {
            val useForegroundService = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            val intent = Intent(context, WebShareForegroundService::class.java)
                .putExtra(EXTRA_STARTED_AS_FOREGROUND, useForegroundService)
            if (useForegroundService) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, WebShareForegroundService::class.java))
            context.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
        }
    }
}
