package com.motoparts

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

/** UI só com framework + cores dinâmicas do sistema, sem depender de lib que muda de ROM pra ROM */
object Ui {
    const val SINGLE = 0
    const val FIRST = 1
    const val MIDDLE = 2
    const val LAST = 3

    fun position(i: Int, n: Int) = when {
        n == 1 -> SINGLE
        i == 0 -> FIRST
        i == n - 1 -> LAST
        else -> MIDDLE
    }

    private fun night(c: Context) =
        (c.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    private fun pick(c: Context, light: Int, dark: Int) = c.getColor(if (night(c)) dark else light)

    fun bg(c: Context) = pick(c, android.R.color.system_surface_light, android.R.color.system_surface_dark)
    fun card(c: Context) = pick(c, android.R.color.system_surface_container_light, android.R.color.system_surface_container_dark)
    fun onSurface(c: Context) = pick(c, android.R.color.system_on_surface_light, android.R.color.system_on_surface_dark)
    fun onVariant(c: Context) = pick(c, android.R.color.system_on_surface_variant_light, android.R.color.system_on_surface_variant_dark)
    fun primary(c: Context) = pick(c, android.R.color.system_primary_light, android.R.color.system_primary_dark)

    private fun cardBg(c: Context, pos: Int): RippleDrawable {
        val big = c.dp(28).toFloat()
        val small = c.dp(4).toFloat()
        val top = if (pos == SINGLE || pos == FIRST) big else small
        val bottom = if (pos == SINGLE || pos == LAST) big else small
        val radii = floatArrayOf(top, top, top, top, bottom, bottom, bottom, bottom)
        val shape = GradientDrawable().apply {
            setColor(card(c))
            cornerRadii = radii
        }
        val mask = GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadii = radii
        }
        val ripple = (onSurface(c) and 0x00FFFFFF) or 0x22000000
        return RippleDrawable(ColorStateList.valueOf(ripple), shape, mask)
    }

    fun header(c: Context, title: String, onBack: (() -> Unit)?): View {
        val h = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(c.dp(20), c.dp(12), c.dp(20), c.dp(16))
        }
        if (onBack != null) {
            val b = ImageView(c).apply {
                setImageResource(R.drawable.ic_back)
                imageTintList = ColorStateList.valueOf(onSurface(c))
                scaleType = ImageView.ScaleType.CENTER
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(card(c))
                }
                setOnClickListener { onBack() }
            }
            h.addView(b, LinearLayout.LayoutParams(c.dp(48), c.dp(48)).apply { marginEnd = c.dp(16) })
        }
        h.addView(TextView(c).apply {
            text = title
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, 500, false)
            setTextColor(onSurface(c))
        })
        return h
    }

    fun row(
        c: Context,
        title: String,
        summary: String?,
        pos: Int,
        checked: Boolean = false,
        onClick: (() -> Unit)? = null,
    ): View {
        val row = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = c.dp(72)
            setPadding(c.dp(24), c.dp(16), c.dp(20), c.dp(16))
            background = cardBg(c, pos)
            if (onClick != null) {
                isClickable = true
                setOnClickListener { onClick() }
            }
        }
        val col = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        col.addView(TextView(c).apply {
            text = title
            textSize = 17f
            setTextColor(onSurface(c))
        })
        if (summary != null) {
            col.addView(TextView(c).apply {
                text = summary
                textSize = 14f
                setTextColor(onVariant(c))
            })
        }
        row.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (checked) {
            val check = ImageView(c).apply {
                setImageResource(R.drawable.ic_check)
                imageTintList = ColorStateList.valueOf(primary(c))
            }
            row.addView(check, LinearLayout.LayoutParams(c.dp(24), c.dp(24)))
        }
        row.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = if (pos == FIRST || pos == SINGLE) 0 else c.dp(2) }
        return row
    }

    fun gap(c: Context): View = View(c).apply {
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, c.dp(12))
    }

    fun slider(c: Context, title: String, min: Int, max: Int, value: Int, onDone: (Int) -> Unit): View {
        val box = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(c.dp(24), c.dp(16), c.dp(24), c.dp(8))
            background = cardBg(c, SINGLE)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        val head = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        head.addView(TextView(c).apply {
            text = title
            textSize = 17f
            setTextColor(onSurface(c))
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val label = TextView(c).apply {
            text = "$value%"
            textSize = 17f
            setTextColor(primary(c))
        }
        head.addView(label)
        box.addView(head)
        box.addView(SeekBar(c).apply {
            this.max = max - min
            progress = value - min
            progressTintList = ColorStateList.valueOf(primary(c))
            thumbTintList = ColorStateList.valueOf(primary(c))
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar, p: Int, fromUser: Boolean) {
                    label.text = "${p + min}%"
                }

                override fun onStartTrackingTouch(s: SeekBar) {}

                override fun onStopTrackingTouch(s: SeekBar) {
                    onDone(s.progress + min)
                }
            })
        })
        return box
    }

    fun note(c: Context, text: String): View = TextView(c).apply {
        this.text = text
        textSize = 13f
        setTextColor(onVariant(c))
        setPadding(c.dp(24), c.dp(16), c.dp(24), 0)
    }
}
