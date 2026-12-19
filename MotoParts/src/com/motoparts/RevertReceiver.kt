package com.motoparts

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Alarme de backup e boot: se ficou algo pendente sem confirmação, volta pro modo anterior. */
class RevertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Pending.revertNow(context)
    }
}
