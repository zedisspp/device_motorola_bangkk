package com.motoparts

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BatteryBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (BatteryAlarm.enabled(context)) BatteryAlarm.sync(context)
    }
}
