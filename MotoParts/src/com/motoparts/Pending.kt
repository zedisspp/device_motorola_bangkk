package com.motoparts

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock

/**
 * Rede de segurança da troca de resolução.
 * Guarda o modo anterior, e se o usuário não confirmar, volta sozinho.
 * Três camadas: contador na tela, alarme de backup e receiver no boot.
 */
object Pending {
    const val CONFIRM_MS = 10_000L
    private const val BACKUP_MS = 3_000L
    private const val ACTION = "com.motoparts.action.REVERT"

    // device protected, pra o receiver conseguir ler no LOCKED_BOOT_COMPLETED
    private fun prefs(c: Context) =
        c.createDeviceProtectedStorageContext().getSharedPreferences("pending", Context.MODE_PRIVATE)

    private fun alarmIntent(c: Context): PendingIntent =
        PendingIntent.getBroadcast(
            c, 0,
            Intent(c, RevertReceiver::class.java).setAction(ACTION),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    fun arm(c: Context, prev: Mode) {
        val deadline = SystemClock.elapsedRealtime() + CONFIRM_MS
        prefs(c).edit()
            .putBoolean("on", true)
            .putInt("w", prev.width)
            .putInt("h", prev.height)
            .putInt("d", prev.density)
            .putLong("deadline", deadline)
            .commit()
        c.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(
            AlarmManager.ELAPSED_REALTIME_WAKEUP, deadline + BACKUP_MS, alarmIntent(c)
        )
    }

    /** -1 = nada pendente, 0 = prazo estourou, senão ms restantes */
    fun remaining(c: Context): Long {
        val p = prefs(c)
        if (!p.getBoolean("on", false)) return -1L
        val left = p.getLong("deadline", 0L) - SystemClock.elapsedRealtime()
        return left.coerceIn(0L, CONFIRM_MS)
    }

    fun disarm(c: Context) {
        prefs(c).edit().clear().commit()
        c.getSystemService(AlarmManager::class.java).cancel(alarmIntent(c))
    }

    fun revertNow(c: Context) {
        val p = prefs(c)
        if (!p.getBoolean("on", false)) return
        val prev = Mode(p.getInt("w", 0), p.getInt("h", 0), p.getInt("d", 0))
        disarm(c)
        try {
            if (prev.width <= 0) DisplayController.reset() else DisplayController.apply(prev)
        } catch (_: Exception) {
        }
    }
}
