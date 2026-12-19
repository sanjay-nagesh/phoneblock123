package com.sanjay.pactlock

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import kotlin.concurrent.thread

/** Checks and reports the things that would let someone get around the lock. */
object Tamper {
    fun a11yOn(c: Context): Boolean {
        val me = ComponentName(c, LockService::class.java).flattenToString()
        val enabled = Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return enabled.split(':').any { it.equals(me, ignoreCase = true) }
    }

    fun adminComponent(c: Context) = ComponentName(c, AdminReceiver::class.java)

    fun adminOn(c: Context): Boolean {
        val dpm = c.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        return dpm.isAdminActive(adminComponent(c))
    }

    fun heartbeatParams(c: Context) = mapOf(
        "action" to "heartbeat",
        "a11y" to if (a11yOn(c)) "1" else "0",
        "admin" to if (adminOn(c)) "1" else "0",
        "pact" to if (Store.pactActive(c)) "1" else "0",
        "locked" to Store.locked(c).size.toString()
    )

    /** Fire-and-forget heartbeat, used right after settings change. */
    fun beatNow(c: Context) {
        val app = c.applicationContext
        if (Store.backendUrl(app).isEmpty()) return
        thread {
            try {
                Api.call(app, heartbeatParams(app))
                Store.setLastBeat(app, System.currentTimeMillis())
            } catch (_: Exception) {
            }
        }
    }

    fun alert(c: Context, kind: String) {
        val app = c.applicationContext
        if (Store.backendUrl(app).isEmpty()) return
        thread { try { Api.call(app, mapOf("action" to "alert", "kind" to kind)) } catch (_: Exception) {} }
    }
}
