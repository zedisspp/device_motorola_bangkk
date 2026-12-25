package com.motoparts

import android.graphics.Point
import android.os.UserHandle
import android.view.Display
import android.view.IWindowManager
import android.view.WindowManagerGlobal

data class Mode(val width: Int, val height: Int, val density: Int)

data class Preset(val mode: Mode, val labelRes: Int, val isNative: Boolean)

/**
 * Mesmo mecanismo do `wm size` e `wm density`.
 * Precisa de WRITE_SECURE_SETTINGS (privapp-permissions) e platform_apis.
 * Os presets saem do tamanho nativo do painel, então funciona em qualquer aparelho.
 */
object DisplayController {
    private const val DISPLAY = Display.DEFAULT_DISPLAY

    private val wm: IWindowManager
        get() = WindowManagerGlobal.getWindowManagerService()!!

    private val user: Int
        get() = UserHandle.myUserId()

    fun nativeMode(): Mode {
        val p = Point()
        wm.getInitialDisplaySize(DISPLAY, p)
        return Mode(p.x, p.y, wm.getInitialDisplayDensity(DISPLAY))
    }

    fun current(): Mode {
        val p = Point()
        wm.getBaseDisplaySize(DISPLAY, p)
        return Mode(p.x, p.y, wm.getBaseDisplayDensity(DISPLAY))
    }

    fun presets(): List<Preset> {
        val n = nativeMode()
        val short = minOf(n.width, n.height)
        val labels = mapOf(
            720 to R.string.preset_hd,
            900 to R.string.preset_balanced,
            1080 to R.string.preset_fhd,
            1440 to R.string.preset_qhd,
        )
        val out = mutableListOf<Preset>()
        for ((side, label) in labels) {
            if (side > short) continue
            out += Preset(scaled(n, side.toFloat() / short), label, side == short)
        }
        if (short !in labels.keys) out += Preset(n, R.string.preset_native, false)
        return out.sortedByDescending { it.mode.width }
    }

    fun apply(m: Mode) {
        val n = nativeMode()
        if (m.width == n.width && m.height == n.height) {
            reset()
        } else {
            wm.setForcedDisplaySize(DISPLAY, m.width, m.height)
            wm.setForcedDisplayDensityForUser(DISPLAY, m.density, user)
        }
    }

    fun reset() {
        wm.clearForcedDisplaySize(DISPLAY)
        wm.clearForcedDisplayDensityForUser(DISPLAY, user)
    }

    private fun scaled(n: Mode, r: Float): Mode =
        if (r >= 1f) n
        else Mode(even(n.width * r), even(n.height * r), Math.round(n.density * r))

    private fun even(v: Float): Int {
        val r = Math.round(v)
        return if (r % 2 == 0) r else r + 1
    }
}
