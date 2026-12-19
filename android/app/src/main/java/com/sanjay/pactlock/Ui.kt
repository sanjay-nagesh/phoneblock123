package com.sanjay.pactlock

import android.content.Context
import android.graphics.Typeface
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.DateFormat
import java.util.Date

/** Tiny view helpers so the app needs no layout XML. */
object Ui {
    fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()

    fun column(c: Context) = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        val pad = dp(c, 20)
        setPadding(pad, pad, pad, pad)
    }

    fun scroll(c: Context, v: View) = ScrollView(c).apply { addView(v) }

    fun title(c: Context, s: String) = TextView(c).apply {
        text = s
        textSize = 22f
        setTypeface(typeface, Typeface.BOLD)
        setPadding(0, 0, 0, dp(c, 12))
    }

    fun header(c: Context, s: String) = TextView(c).apply {
        text = s
        textSize = 17f
        setTypeface(typeface, Typeface.BOLD)
        setPadding(0, dp(c, 18), 0, dp(c, 4))
    }

    fun text(c: Context, s: String) = TextView(c).apply {
        text = s
        textSize = 15f
        setPadding(0, dp(c, 4), 0, dp(c, 4))
    }

    fun input(c: Context, hint: String, value: String = "", numeric: Boolean = false) = EditText(c).apply {
        this.hint = hint
        setText(value)
        setSingleLine(true)
        if (numeric) inputType = InputType.TYPE_CLASS_NUMBER
    }

    fun button(c: Context, s: String, onClick: () -> Unit) = Button(c).apply {
        text = s
        setOnClickListener { onClick() }
    }

    fun time(t: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(t))

    fun appLabel(c: Context, pkg: String): String = try {
        val pm = c.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (e: Exception) {
        pkg
    }
}
