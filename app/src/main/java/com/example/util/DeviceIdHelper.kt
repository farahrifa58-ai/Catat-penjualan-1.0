package com.example.util

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import java.util.UUID

object DeviceIdHelper {
    private const val PREFS_NAME = "catat_jualan_device_lock_prefs"
    private const val KEY_PERSISTENT_DEVICE_ID = "persistent_device_id"
    private const val KNOWN_EMULATOR_FALLBACK_ID = "9774d56d682e549c"

    @SuppressLint("HardwareIds")
    fun getDeviceId(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cached = prefs.getString(KEY_PERSISTENT_DEVICE_ID, null)
        if (!cached.isNullOrBlank()) {
            return cached
        }

        val androidId = try {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        } catch (_: Exception) {
            null
        }

        val generated = if (!androidId.isNullOrBlank() && androidId != KNOWN_EMULATOR_FALLBACK_ID) {
            "AND-${androidId.trim().uppercase()}"
        } else {
            "DEV-${UUID.randomUUID().toString().uppercase()}"
        }

        prefs.edit().putString(KEY_PERSISTENT_DEVICE_ID, generated).apply()
        return generated
    }

    fun getShortDisplayId(deviceId: String): String {
        if (deviceId.isBlank()) return "-"
        return if (deviceId.length <= 16) {
            deviceId
        } else {
            "${deviceId.take(10)}...${deviceId.takeLast(4)}"
        }
    }
}
