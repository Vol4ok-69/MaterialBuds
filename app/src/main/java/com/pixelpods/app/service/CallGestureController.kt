package com.pixelpods.app.service

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.VibratorManager
import android.telecom.TelecomManager
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.util.Log
import android.view.KeyEvent
import androidx.core.content.ContextCompat

/**
 * Multi-layer incoming call monitor & responder for Pixel 9 (Android 17, Dual-SIM + VoIP):
 * 1. TelephonyManager.ACTION_PHONE_STATE_CHANGED BroadcastReceiver (catches ALL SIMs)
 * 2. TelephonyCallback.CallStateListener (fast native callback)
 * 3. AudioManager.OnModeChangedListener (catches MODE_RINGTONE for cellular + VoIP calls)
 * 4. CallNotificationListenerService (handles Telegram/WhatsApp/Discord CallStyle calls)
 */
class CallGestureController(
    private val context: Context,
    private val onRingingChanged: (Boolean) -> Unit,
    private val onLog: (String) -> Unit
) {
    private var telephonyManager: TelephonyManager? = null
    private var audioManager: AudioManager? = null
    private var telephonyCallback: TelephonyCallback? = null
    private var audioModeListener: AudioManager.OnModeChangedListener? = null
    private var phoneStateReceiver: BroadcastReceiver? = null
    private var registered = false

    @Volatile
    private var telephonyRinging = false
    @Volatile
    private var audioModeRinging = false
    @Volatile
    private var voipNotificationRinging = false
    @Volatile
    private var lastReportedRinging = false

    fun hasCallPermissions(): Boolean {
        val readPhone = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        val answerCalls = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ANSWER_PHONE_CALLS
        ) == PackageManager.PERMISSION_GRANTED
        return readPhone && answerCalls
    }

    fun startListening() {
        if (registered) return
        if (!hasCallPermissions()) return

        // 1. BroadcastReceiver catches incoming calls on ALL SIMs (Dual-SIM Pixel safe)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
                val stateStr = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
                Log.i(TAG, "PHONE_STATE broadcast: $stateStr")
                telephonyRinging = stateStr == TelephonyManager.EXTRA_STATE_RINGING
                reevaluateRinging()
            }
        }
        runCatching {
            ContextCompat.registerReceiver(
                context,
                receiver,
                IntentFilter(TelephonyManager.ACTION_PHONE_STATE_CHANGED),
                ContextCompat.RECEIVER_EXPORTED
            )
            phoneStateReceiver = receiver
        }

        // 2. TelephonyCallback for immediate state updates
        val tm = context.getSystemService(TelephonyManager::class.java)
        telephonyManager = tm
        if (tm != null) {
            val cb = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                override fun onCallStateChanged(state: Int) {
                    Log.i(TAG, "TelephonyCallback state=$state")
                    telephonyRinging = state == TelephonyManager.CALL_STATE_RINGING
                    reevaluateRinging()
                }
            }
            runCatching {
                tm.registerTelephonyCallback(context.mainExecutor, cb)
                telephonyCallback = cb
            }.onFailure { err ->
                Log.w(TAG, "TelephonyCallback register failed: ${err.message}")
            }
        }

        // 3. AudioManager.OnModeChangedListener catches MODE_RINGTONE for cellular AND VoIP apps
        val am = context.getSystemService(AudioManager::class.java)
        audioManager = am
        if (am != null) {
            val modeListener = AudioManager.OnModeChangedListener { mode ->
                Log.i(TAG, "AudioManager mode=$mode")
                audioModeRinging = mode == AudioManager.MODE_RINGTONE
                reevaluateRinging()
            }
            runCatching {
                am.addOnModeChangedListener(context.mainExecutor, modeListener)
                audioModeListener = modeListener
                audioModeRinging = am.mode == AudioManager.MODE_RINGTONE
            }
        }

        registered = true
        Log.i(TAG, "CallGestureController active (Dual-SIM + AudioMode + VoIP)")
        onLog("Мониторинг звонков активен (SIM + мессенджеры)")
        reevaluateRinging()
    }

    fun stopListening() {
        if (!registered) return
        phoneStateReceiver?.let { runCatching { context.unregisterReceiver(it) } }
        telephonyCallback?.let { runCatching { telephonyManager?.unregisterTelephonyCallback(it) } }
        audioModeListener?.let { runCatching { audioManager?.removeOnModeChangedListener(it) } }
        phoneStateReceiver = null
        telephonyCallback = null
        audioModeListener = null
        registered = false
        telephonyRinging = false
        audioModeRinging = false
        lastReportedRinging = false
    }

    fun onVoipNotificationRingingChanged(ringing: Boolean) {
        voipNotificationRinging = ringing
        reevaluateRinging()
    }

    private fun reevaluateRinging() {
        val ringingNow = telephonyRinging || audioModeRinging || voipNotificationRinging
        if (ringingNow != lastReportedRinging) {
            lastReportedRinging = ringingNow
            Log.i(TAG, "Ringing state changed -> $ringingNow (tel=$telephonyRinging audio=$audioModeRinging voip=$voipNotificationRinging)")
            onRingingChanged(ringingNow)
        }
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    fun acceptRingingCall(): Boolean {
        // 1. Prefer official CallStyle notification Answer PendingIntent (works 100% on Android 15-17 for Google Phone, Telegram, WhatsApp)
        if (CallNotificationListenerService.triggerAnswer()) {
            vibrateConfirm(doublePulse = false)
            onLog("Жест «Кивок»: звонок принят (CallStyle)")
            return true
        }

        // 2. Cellular TelecomManager fallback
        val telecom = context.getSystemService(TelecomManager::class.java)
        if (telecom != null && hasCallPermissions()) {
            val acceptedCellular = runCatching {
                telecom.acceptRingingCall()
                true
            }.getOrDefault(false)
            if (acceptedCellular) {
                vibrateConfirm(doublePulse = false)
                Log.i(TAG, "Accepted cellular call via TelecomManager")
                onLog("Жест «Кивок»: сотовый звонок принят")
                return true
            }
        }

        // 3. Final fallback: Bluetooth headset hook media key
        val am = context.getSystemService(AudioManager::class.java)
        if (am != null) {
            val now = SystemClock.uptimeMillis()
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_HEADSETHOOK, 0))
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_HEADSETHOOK, 0))
            vibrateConfirm(doublePulse = false)
            Log.i(TAG, "Dispatched KEYCODE_HEADSETHOOK fallback")
            onLog("Жест «Кивок»: отправлена команда ответа")
            return true
        }
        return false
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    fun rejectRingingCall(): Boolean {
        // 1. Prefer official CallStyle notification Decline PendingIntent (works 100% on Android 15-17)
        if (CallNotificationListenerService.triggerDecline()) {
            vibrateConfirm(doublePulse = true)
            onLog("Жест «Покачивание»: звонок отклонён (CallStyle)")
            return true
        }

        // 2. Cellular TelecomManager fallback
        val telecom = context.getSystemService(TelecomManager::class.java)
        if (telecom != null && hasCallPermissions()) {
            val ended = runCatching { telecom.endCall() }.getOrDefault(false)
            if (ended) {
                vibrateConfirm(doublePulse = true)
                Log.i(TAG, "Rejected cellular call via TelecomManager.endCall()")
                onLog("Жест «Покачивание»: сотовый звонок отклонён")
                return true
            }
        }
        return false
    }

    private fun vibrateConfirm(doublePulse: Boolean) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(VibratorManager::class.java) ?: return
                val effect = if (doublePulse) {
                    VibrationEffect.createWaveform(longArrayOf(0, 45, 65, 45), -1)
                } else {
                    VibrationEffect.createOneShot(60, VibrationEffect.DEFAULT_AMPLITUDE)
                }
                vm.defaultVibrator.vibrate(effect)
            }
        }
    }

    companion object {
        private const val TAG = "CallGesture"
    }
}
