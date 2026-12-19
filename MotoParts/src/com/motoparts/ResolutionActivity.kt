package com.motoparts

import android.app.AlertDialog
import android.os.CountDownTimer
import android.widget.Toast

class ResolutionActivity : BaseActivity() {
    override val screenTitle = R.string.resolution_title

    private var timer: CountDownTimer? = null
    private var dialog: AlertDialog? = null

    override fun onResume() {
        super.onResume()
        render()
        checkPending()
    }

    override fun onPause() {
        timer?.cancel()
        dialog?.dismiss()
        dialog = null
        super.onPause()
    }

    private fun render() {
        list.removeAllViews()
        try {
            val cur = DisplayController.current()
            val presets = DisplayController.presets()
            presets.forEachIndexed { i, p ->
                val selected = p.mode.width == cur.width && p.mode.height == cur.height
                val summary = "${p.mode.width} × ${p.mode.height} · ${p.mode.density} dpi"
                list.addView(
                    Ui.row(this, title(p), summary, Ui.position(i, presets.size), selected) {
                        choose(p, cur)
                    }
                )
            }
        } catch (e: Exception) {
            list.addView(Ui.note(this, getString(R.string.apply_failed)))
        }
        list.addView(Ui.note(this, getString(R.string.resolution_hint)))
    }

    private fun title(p: Preset): String {
        val label = getString(p.labelRes)
        return if (p.isNative) getString(R.string.native_fmt, label) else label
    }

    private fun choose(p: Preset, cur: Mode) {
        if (p.mode.width == cur.width && p.mode.height == cur.height) return
        Pending.arm(this, cur)
        try {
            DisplayController.apply(p.mode)
        } catch (e: Exception) {
            Pending.disarm(this)
            Toast.makeText(this, R.string.apply_failed, Toast.LENGTH_LONG).show()
            return
        }
        // a activity costuma recriar com a mudança de densidade, o onResume do novo
        // exemplar mostra o dialog de novo. Aqui cobre o caso de não recriar.
        render()
        checkPending()
    }

    private fun checkPending() {
        val left = Pending.remaining(this)
        if (left < 0L) return
        if (left == 0L) {
            Pending.revertNow(this)
            render()
            return
        }
        timer?.cancel()
        dialog?.dismiss()

        val d = AlertDialog.Builder(this)
            .setTitle(R.string.keep_title)
            .setMessage(getString(R.string.keep_msg, (left + 999) / 1000))
            .setCancelable(false)
            .setPositiveButton(R.string.keep) { _, _ ->
                timer?.cancel()
                Pending.disarm(this)
                render()
            }
            .setNegativeButton(R.string.revert) { _, _ ->
                timer?.cancel()
                Pending.revertNow(this)
            }
            .create()
        dialog = d
        d.show()

        timer = object : CountDownTimer(left, 1000) {
            override fun onTick(ms: Long) {
                d.setMessage(getString(R.string.keep_msg, (ms + 999) / 1000))
            }

            override fun onFinish() {
                d.dismiss()
                Pending.revertNow(this@ResolutionActivity)
            }
        }.start()
    }
}
