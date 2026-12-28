package com.pixelpods.app.service

import android.app.Notification
import android.app.PendingIntent
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.pixelpods.app.data.AirPodsRepository

/**
 * Detects incoming VoIP calls (Telegram, WhatsApp, Discord, etc.) and cellular CallStyle notifications,
 * extracting their official Answer / Decline PendingIntents so AirPods 4 head gestures work everywhere.
 */
class CallNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        Log.i(TAG, "CallNotificationListenerService connected")
        runCatching {
            activeNotifications?.forEach { inspectNotification(it, added = true) }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        inspectNotification(sbn, added = true)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.key == activeCallKey) {
            activeCallKey = null
            activeAnswerIntent = null
            activeDeclineIntent = null
            Log.i(TAG, "Incoming call notification removed (${sbn.packageName})")
            AirPodsRepository.onVoipCallNotificationChanged(ringing = false)
        }
    }

    private fun inspectNotification(sbn: StatusBarNotification, added: Boolean) {
        if (!added) return
        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        // 1. Official Android 12+ CallStyle extras (used by Google Phone, Telegram, WhatsApp, etc.)
        val answerIntent: PendingIntent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelable(Notification.EXTRA_ANSWER_INTENT, PendingIntent::class.java)
        } else {
            @Suppress("DEPRECATION")
            extras.getParcelable(Notification.EXTRA_ANSWER_INTENT)
        }
        val declineIntent: PendingIntent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelable(Notification.EXTRA_DECLINE_INTENT, PendingIntent::class.java)
        } else {
            @Suppress("DEPRECATION")
            extras.getParcelable(Notification.EXTRA_DECLINE_INTENT)
        }

        // 2. Fallback: parse notification actions by title keywords (RU + EN) for apps without CallStyle
        var resolvedAnswer = answerIntent
        var resolvedDecline = declineIntent
        if (resolvedAnswer == null || resolvedDecline == null) {
            val isCallCategory = notification.category == Notification.CATEGORY_CALL
            if (isCallCategory) {
                notification.actions?.forEach { action ->
                    val title = action.title?.toString()?.lowercase().orEmpty()
                    if (resolvedAnswer == null &&
                        (title.contains("ответ") || title.contains("приня") || title.contains("answer") || title.contains("accept"))
                    ) {
                        resolvedAnswer = action.actionIntent
                    } else if (resolvedDecline == null &&
                        (title.contains("отклон") || title.contains("сброс") || title.contains("decline") || title.contains("reject") || title.contains("dismiss"))
                    ) {
                        resolvedDecline = action.actionIntent
                    }
                }
            }
        }

        val isIncomingCall = resolvedAnswer != null && resolvedDecline != null
        if (isIncomingCall) {
            activeCallKey = sbn.key
            activeAnswerIntent = resolvedAnswer
            activeDeclineIntent = resolvedDecline
            Log.i(TAG, "Incoming call notification detected from ${sbn.packageName}")
            AirPodsRepository.onVoipCallNotificationChanged(ringing = true)
        } else if (sbn.key == activeCallKey) {
            // Same notification updated to "Ongoing call" (no longer has Answer button)
            activeCallKey = null
            activeAnswerIntent = null
            activeDeclineIntent = null
            Log.i(TAG, "Call notification transitioned to ongoing (${sbn.packageName})")
            AirPodsRepository.onVoipCallNotificationChanged(ringing = false)
        }
    }

    companion object {
        private const val TAG = "CallGesture"

        @Volatile
        private var activeCallKey: String? = null
        @Volatile
        private var activeAnswerIntent: PendingIntent? = null
        @Volatile
        private var activeDeclineIntent: PendingIntent? = null

        fun hasActiveIncomingNotification(): Boolean =
            activeAnswerIntent != null || activeDeclineIntent != null

        fun triggerAnswer(): Boolean {
            val pi = activeAnswerIntent ?: return false
            return runCatching {
                pi.send()
                Log.i(TAG, "Triggered notification Answer PendingIntent")
                true
            }.getOrElse { err ->
                Log.w(TAG, "Failed to send Answer PendingIntent: ${err.message}")
                false
            }
        }

        fun triggerDecline(): Boolean {
            val pi = activeDeclineIntent ?: return false
            return runCatching {
                pi.send()
                Log.i(TAG, "Triggered notification Decline PendingIntent")
                true
            }.getOrElse { err ->
                Log.w(TAG, "Failed to send Decline PendingIntent: ${err.message}")
                false
            }
        }
    }
}
