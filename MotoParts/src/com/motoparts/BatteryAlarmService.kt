package com.motoparts

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.BatteryManager
import android.os.IBinder
import android.os.VibrationEffect
import android.os.VibratorManager
import android.provider.Settings

class BatteryAlarmService : Service() {
    private var fired = false
    private var registered = false
    private var ringtone: Ringtone? = null

    private val alarmAttrs = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            handle(intent)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            silence()
            return START_STICKY
        }
        createChannels()
        startForeground(ID_MONITOR, monitorNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        if (!BatteryAlarm.enabled(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!registered) {
            registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            registered = true
        }
        return START_STICKY
    }

    override fun onDestroy() {
        if (registered) unregisterReceiver(receiver)
        registered = false
        silence()
        super.onDestroy()
    }

    private fun handle(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        if (level < 0 || scale <= 0) return
        val pct = level * 100 / scale
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        if (plugged && pct >= BatteryAlarm.target(this)) {
            if (!fired) {
                fired = true
                fire(pct)
            }
        } else {
            fired = false
            silence()
        }
    }

    private fun fire(pct: Int) {
        val sound = BatteryAlarm.mode(this) == BatteryAlarm.MODE_SOUND
        val b = Notification.Builder(this, if (sound) CH_ALARM else CH_NOTIFY)
            .setSmallIcon(R.drawable.ic_battery_alarm)
            .setContentTitle(getString(R.string.alarm_fired_title))
            .setContentText(getString(R.string.alarm_fired_text, pct))
            .setCategory(Notification.CATEGORY_ALARM)
            .setContentIntent(openIntent())
            .setAutoCancel(!sound)
        if (sound) {
            b.setOngoing(true).addAction(stopAction())
            ring()
        }
        getSystemService(NotificationManager::class.java).notify(ID_ALARM, b.build())
    }

    private fun ring() {
        val r = RingtoneManager.getRingtone(this, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)) ?: return
        r.audioAttributes = alarmAttrs
        r.isLooping = true
        r.play()
        ringtone = r
        getSystemService(VibratorManager::class.java).defaultVibrator
            .vibrate(VibrationEffect.createWaveform(longArrayOf(0, 600, 400), 0), alarmAttrs)
    }

    private fun silence() {
        ringtone?.stop()
        ringtone = null
        getSystemService(VibratorManager::class.java).defaultVibrator.cancel()
        getSystemService(NotificationManager::class.java).cancel(ID_ALARM)
    }

    private fun createChannels() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_MONITOR, getString(R.string.channel_monitor), NotificationManager.IMPORTANCE_MIN)
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_ALARM, getString(R.string.channel_alarm), NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(null, null)
                enableVibration(false)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_NOTIFY, getString(R.string.channel_notify), NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(
                    Settings.System.DEFAULT_NOTIFICATION_URI,
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build()
                )
            }
        )
    }

    private fun monitorNotification(): Notification =
        Notification.Builder(this, CH_MONITOR)
            .setSmallIcon(R.drawable.ic_battery_alarm)
            .setContentTitle(getString(R.string.alarm_title))
            .setContentText(getString(R.string.alarm_monitor_text, BatteryAlarm.target(this)))
            .setContentIntent(openIntent())
            .setOngoing(true)
            .build()

    private fun openIntent(): PendingIntent =
        PendingIntent.getActivity(
            this, 0, Intent(this, BatteryAlarmActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )

    private fun stopAction(): Notification.Action =
        Notification.Action.Builder(
            Icon.createWithResource(this, R.drawable.ic_check),
            getString(R.string.alarm_stop),
            PendingIntent.getService(
                this, 1,
                Intent(this, BatteryAlarmService::class.java).setAction(ACTION_STOP),
                PendingIntent.FLAG_IMMUTABLE
            )
        ).build()

    companion object {
        private const val ACTION_STOP = "com.motoparts.action.STOP_ALARM"
        private const val CH_MONITOR = "alarm_monitor"
        private const val CH_ALARM = "alarm_sound"
        private const val CH_NOTIFY = "alarm_notify"
        private const val ID_MONITOR = 1
        private const val ID_ALARM = 2
    }
}
