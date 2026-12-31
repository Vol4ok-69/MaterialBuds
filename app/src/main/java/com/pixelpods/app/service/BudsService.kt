package com.pixelpods.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.pixelpods.app.MainActivity
import com.pixelpods.app.R
import com.pixelpods.app.data.BudsRepository
import com.pixelpods.app.protocol.BudsState
import com.pixelpods.app.ui.i18n.resolveStrings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch

class BudsService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        BudsRepository.init(this)
        createNotificationChannel()
        val initialState = BudsRepository.state.value
        val initialNotification = buildNotification(initialState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
            )
        } else {
            startForeground(NOTIFICATION_ID, initialNotification)
        }
        if (!initialState.notificationEnabled) {
            hideNotification()
        }

        BudsRepository.startMonitoring()

        serviceScope.launch {
            BudsRepository.state
                .distinctUntilChangedBy {
                    listOf(
                        it.deviceName,
                        it.isConnected,
                        it.connectionSource,
                        it.leftBattery,
                        it.rightBattery,
                        it.caseBattery,
                        it.leftCharging,
                        it.rightCharging,
                        it.caseCharging,
                        it.notificationEnabled,
                        it.languageOverride
                    )
                }
                .collectLatest { state ->
                    if (state.notificationEnabled) {
                        showForegroundNotification(state)
                    } else {
                        hideNotification()
                    }
                }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        BudsRepository.init(this)
        val asForeground = intent?.getBooleanExtra(EXTRA_AS_FOREGROUND, false) == true
        val state = BudsRepository.state.value
        if (asForeground || state.notificationEnabled) {
            showForegroundNotification(state)
            if (!state.notificationEnabled) {
                hideNotification()
            }
        } else {
            hideNotification()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        BudsRepository.stopMonitoring()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun showForegroundNotification(state: BudsState) {
        val notification = buildNotification(state)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.onFailure {
            getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, notification)
        }
    }

    private fun hideNotification() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val s = resolveStrings(BudsRepository.state.value.languageOverride)
        val channel = NotificationChannel(
            CHANNEL_ID,
            s.notifChannelName,
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = s.notifChannelDesc
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(state: BudsState): Notification {
        val s = resolveStrings(state.languageOverride)
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (state.isConnected) state.deviceName else "MaterialBuds"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_airpods_tile)
            .setContentTitle(title)
            .setContentText(
                if (state.isConnected) state.summaryString(s.summaryCasePrefix, s.summaryDisconnected)
                else s.notifWaiting
            )
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "materialbuds_battery_channel"
        private const val NOTIFICATION_ID = 1001
        private const val EXTRA_AS_FOREGROUND = "extra_as_foreground"

        fun start(context: Context) {
            BudsRepository.init(context)
            val wantForeground = BudsRepository.state.value.notificationEnabled
            val intent = Intent(context, BudsService::class.java).apply {
                putExtra(EXTRA_AS_FOREGROUND, wantForeground)
            }
            runCatching {
                if (wantForeground) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }
    }
}
