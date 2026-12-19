package com.motoparts

import android.content.Intent

/**
 * Tela inicial do MotoParts (a que abre quando toca na entrada do Settings).
 * Pra adicionar opção nova: cria a Activity e põe uma linha em `entries`.
 */
class MotoPartsActivity : BaseActivity() {
    override val screenTitle = R.string.app_name

    private class Entry(val title: Int, val summary: () -> String?, val target: Class<*>)

    private val entries = listOf(
        Entry(R.string.resolution_title, { resolutionSummary() }, ResolutionActivity::class.java),
        Entry(R.string.alarm_title, { alarmSummary() }, BatteryAlarmActivity::class.java),
    )

    override fun onResume() {
        super.onResume()
        list.removeAllViews()
        entries.forEachIndexed { i, e ->
            list.addView(
                Ui.row(this, getString(e.title), e.summary(), Ui.position(i, entries.size)) {
                    startActivity(Intent(this, e.target))
                }
            )
        }
    }

    private fun alarmSummary(): String =
        if (BatteryAlarm.enabled(this)) getString(R.string.alarm_on_fmt, BatteryAlarm.target(this))
        else getString(R.string.alarm_off)

    private fun resolutionSummary(): String? = try {
        val m = DisplayController.current()
        "${m.width} × ${m.height} · ${m.density} dpi"
    } catch (e: Exception) {
        null
    }
}
