package com.nanami.koishi.feature.tools.lan_transfer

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

class LanTransferForegroundService : Service(), KoinComponent {

    private val engine by inject<LanTransferEngine>()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var started = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        engine.initialize()
        serviceScope.launch {
            engine.uiState.collect { state ->
                if (!started) return@collect
                when (resolveServiceAction(state)) {
                    LanTransferServiceAction.STOP -> stopAndClearNotification()
                    LanTransferServiceAction.WAIT_FOR_INITIALIZATION -> Unit
                    LanTransferServiceAction.KEEP_ACTIVE -> {
                        getSystemService(NotificationManager::class.java)
                            ?.notify(NOTIFICATION_ID, buildNotification(state))
                    }
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        engine.initialize()
        if (intent?.action == ACTION_CANCEL) {
            intent.getStringExtra(EXTRA_TRANSFER_ID)?.let { id ->
                engine.onEvent(LanTransferUiEvent.OnCancelTransfer(id))
            }
        }
        val state = engine.uiState.value
        val startedAsForeground = intent?.getBooleanExtra(EXTRA_STARTED_AS_FOREGROUND, false) == true
        when (resolveServiceAction(state)) {
            LanTransferServiceAction.STOP -> {
                started = false
                if (startedAsForeground) {
                    startForeground(NOTIFICATION_ID, buildNotification(state))
                }
                stopAndClearNotification()
            }
            LanTransferServiceAction.WAIT_FOR_INITIALIZATION,
            LanTransferServiceAction.KEEP_ACTIVE -> {
                startForeground(NOTIFICATION_ID, buildNotification(state))
                started = true
            }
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

    private fun buildNotification(state: LanTransferUiState): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager?.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.lan_transfer_title),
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
        val spec = resolveNotificationSpec(state)
        val contentText = when (val content = spec.content) {
            is LanTransferNotificationContent.IncomingText -> getString(
                R.string.lan_transfer_notification_text,
                content.peerAlias
            )
            is LanTransferNotificationContent.IncomingFiles -> getString(
                R.string.lan_transfer_notification_incoming,
                content.peerAlias,
                content.fileCount
            )
            is LanTransferNotificationContent.TransferProgress -> when (content.direction) {
                TransferDirection.SENDING -> if (content.activeCount > 1) {
                    getString(
                        R.string.lan_transfer_notification_sending_multi,
                        content.fileName,
                        content.progressPercent,
                        content.activeCount
                    )
                } else {
                    getString(
                        R.string.lan_transfer_notification_sending,
                        content.fileName,
                        content.progressPercent
                    )
                }
                TransferDirection.RECEIVING -> if (content.activeCount > 1) {
                    getString(
                        R.string.lan_transfer_notification_receiving_multi,
                        content.fileName,
                        content.progressPercent,
                        content.activeCount
                    )
                } else {
                    getString(
                        R.string.lan_transfer_notification_receiving,
                        content.fileName,
                        content.progressPercent
                    )
                }
            }
            LanTransferNotificationContent.Idle -> getString(R.string.lan_transfer_receive_desc)
        }
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.lan_transfer_title))
            .setContentText(contentText)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentIntent)
        val progressPercent = spec.progressPercent
        if (progressPercent != null) {
            builder.setProgress(100, progressPercent, false)
        } else {
            builder.setProgress(0, 0, false)
        }
        val cancelTransferId = spec.cancelTransferId
        if (cancelTransferId != null) {
            val cancelIntent = Intent(this, LanTransferForegroundService::class.java)
                .setAction(ACTION_CANCEL)
                .putExtra(EXTRA_TRANSFER_ID, cancelTransferId)
            val cancelPendingIntent = PendingIntent.getService(
                this,
                1,
                cancelIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            builder.addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                getString(R.string.lan_transfer_cancel),
                cancelPendingIntent
            )
        }
        return builder.build()
    }

    companion object {
        private const val CHANNEL_ID = "lan_transfer_receive"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_CANCEL = "com.nanami.koishi.lan_transfer.CANCEL"
        private const val EXTRA_TRANSFER_ID = "transfer_id"
        private const val EXTRA_STARTED_AS_FOREGROUND = "started_as_foreground"

        fun start(context: Context) {
            val useForegroundService = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            val intent = Intent(context, LanTransferForegroundService::class.java)
                .putExtra(EXTRA_STARTED_AS_FOREGROUND, useForegroundService)
            if (useForegroundService) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, LanTransferForegroundService::class.java))
            context.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
        }
    }
}

internal enum class LanTransferServiceAction {
    WAIT_FOR_INITIALIZATION,
    KEEP_ACTIVE,
    STOP
}

internal sealed interface LanTransferNotificationContent {
    data class IncomingText(val peerAlias: String) : LanTransferNotificationContent
    data class IncomingFiles(val peerAlias: String, val fileCount: Int) : LanTransferNotificationContent
    data class TransferProgress(
        val fileName: String,
        val direction: TransferDirection,
        val progressPercent: Int,
        val activeCount: Int
    ) : LanTransferNotificationContent
    data object Idle : LanTransferNotificationContent
}

internal data class LanTransferNotificationSpec(
    val content: LanTransferNotificationContent,
    val progressPercent: Int?,
    val cancelTransferId: String?
)

internal fun resolveServiceAction(state: LanTransferUiState): LanTransferServiceAction {
    val hasActiveTransfer = state.transfers.any { it.status == TransferItemStatus.IN_PROGRESS }
    return when {
        state.receiveEnabled || hasActiveTransfer -> LanTransferServiceAction.KEEP_ACTIVE
        state.isLoading -> LanTransferServiceAction.WAIT_FOR_INITIALIZATION
        else -> LanTransferServiceAction.STOP
    }
}

internal fun resolveNotificationSpec(state: LanTransferUiState): LanTransferNotificationSpec {
    return when (val incoming = state.incomingRequest) {
        is IncomingRequestUi.Text -> LanTransferNotificationSpec(
            content = LanTransferNotificationContent.IncomingText(incoming.peerAlias),
            progressPercent = null,
            cancelTransferId = null
        )
        is IncomingRequestUi.Files -> LanTransferNotificationSpec(
            content = LanTransferNotificationContent.IncomingFiles(incoming.peerAlias, incoming.fileCount),
            progressPercent = null,
            cancelTransferId = null
        )
        null -> {
            val activeTransfers = state.transfers.filter { it.status == TransferItemStatus.IN_PROGRESS }
            val activeTransfer = activeTransfers.firstOrNull { it.progress > 0f && it.progress < 1f }
                ?: activeTransfers.firstOrNull { it.progress > 0f }
                ?: activeTransfers.firstOrNull()
            if (activeTransfer != null) {
                val percent = (activeTransfer.progress * 100f).toInt().coerceIn(0, 100)
                LanTransferNotificationSpec(
                    content = LanTransferNotificationContent.TransferProgress(
                        fileName = activeTransfer.fileName,
                        direction = activeTransfer.direction,
                        progressPercent = percent,
                        activeCount = activeTransfers.size
                    ),
                    progressPercent = percent,
                    cancelTransferId = activeTransfer.id
                )
            } else {
                LanTransferNotificationSpec(
                    content = LanTransferNotificationContent.Idle,
                    progressPercent = null,
                    cancelTransferId = null
                )
            }
        }
    }
}
