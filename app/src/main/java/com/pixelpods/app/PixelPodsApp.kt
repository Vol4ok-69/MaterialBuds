package com.pixelpods.app

import android.app.Application
import android.os.Build
import android.util.Log
import com.pixelpods.app.data.AirPodsRepository
import org.lsposed.hiddenapibypass.HiddenApiBypass

class PixelPodsApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                HiddenApiBypass.addHiddenApiExemptions("Landroid/bluetooth/")
                Log.i(TAG, "HiddenApiBypass enabled for android.bluetooth")
            }.onFailure {
                Log.w(TAG, "HiddenApiBypass failed: ${it.message}")
            }
        }
        AirPodsRepository.init(this)
    }

    companion object {
        private const val TAG = "PixelPodsApp"
    }
}
