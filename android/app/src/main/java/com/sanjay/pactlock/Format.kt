package com.sanjay.pactlock

import android.content.Context
import java.text.DateFormat
import java.util.Date

object Format {
    fun time(t: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(t))

    fun ago(t: Long): String {
        if (t <= 0) return "not yet"
        val m = (System.currentTimeMillis() - t) / 60_000
        return when {
            m < 1 -> "just now"
            m < 60 -> "$m min ago"
            m < 24 * 60 -> "${m / 60} h ago"
            else -> "${m / (24 * 60)} d ago"
        }
    }

    fun appLabel(c: Context, pkg: String): String = try {
        val pm = c.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (e: Exception) {
        pkg
    }
}
