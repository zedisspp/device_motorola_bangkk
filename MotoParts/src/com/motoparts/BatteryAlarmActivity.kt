package com.motoparts

import android.Manifest
import android.content.pm.PackageManager

class BatteryAlarmActivity : BaseActivity() {
    override val screenTitle = R.string.alarm_title

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        list.removeAllViews()
        val on = BatteryAlarm.enabled(this)
        val target = BatteryAlarm.target(this)
        val mode = BatteryAlarm.mode(this)
        val summary = if (on) getString(R.string.alarm_on_fmt, target) else getString(R.string.alarm_off)

        list.addView(Ui.row(this, getString(R.string.alarm_enable), summary, Ui.SINGLE, on) {
            if (!on && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
            }
            BatteryAlarm.setEnabled(this, !on)
            render()
        })
        list.addView(Ui.gap(this))
        list.addView(
            Ui.slider(this, getString(R.string.alarm_level), BatteryAlarm.MIN, BatteryAlarm.MAX, target) {
                BatteryAlarm.setTarget(this, it)
                render()
            }
        )
        list.addView(Ui.gap(this))
        val modes = listOf(
            R.string.alarm_mode_sound to BatteryAlarm.MODE_SOUND,
            R.string.alarm_mode_notify to BatteryAlarm.MODE_NOTIFY,
        )
        modes.forEachIndexed { i, (label, value) ->
            list.addView(
                Ui.row(this, getString(label), null, Ui.position(i, modes.size), mode == value) {
                    BatteryAlarm.setMode(this, value)
                    render()
                }
            )
        }
        list.addView(Ui.note(this, getString(R.string.alarm_hint)))
    }
}
