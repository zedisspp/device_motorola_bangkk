package com.motoparts

import android.content.Context
import android.content.Intent

object BatteryAlarm {
    const val MODE_SOUND = 0
    const val MODE_NOTIFY = 1
    const val MIN = 50
    const val MAX = 100
    const val DEFAULT = 80

    private fun prefs(c: Context) = c.getSharedPreferences("battery_alarm", Context.MODE_PRIVATE)

    fun enabled(c: Context) = prefs(c).getBoolean("enabled", false)
    fun target(c: Context) = prefs(c).getInt("target", DEFAULT)
    fun mode(c: Context) = prefs(c).getInt("mode", MODE_SOUND)

    fun setEnabled(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean("enabled", v).apply()
        sync(c)
    }

    fun setTarget(c: Context, v: Int) {
        prefs(c).edit().putInt("target", v).apply()
        sync(c)
    }

    fun setMode(c: Context, v: Int) {
        prefs(c).edit().putInt("mode", v).apply()
    }

    fun sync(c: Context) {
        val i = Intent(c, BatteryAlarmService::class.java)
        if (enabled(c)) c.startForegroundService(i) else c.stopService(i)
    }
}
