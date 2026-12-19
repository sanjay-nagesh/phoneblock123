package com.sanjay.pactlock

import android.content.Context
import java.io.IOException

/** Unlock / edit requests. Call from a background thread. */
object Requests {
    fun send(c: Context, type: String, minutes: Int, reason: String, app: String) {
        val r = Api.call(
            c, mapOf(
                "action" to "request", "type" to type, "minutes" to minutes.toString(),
                "reason" to reason, "app" to app
            )
        )
        if (!r.optBoolean("ok")) throw IOException(r.optString("error", "request failed"))
        Store.setPending(c, Store.Pending(r.getString("id"), type, minutes, app))
    }

    /** Returns "none", "pending", "approved" or "denied", and applies the result locally. */
    fun poll(c: Context): String {
        val pd = Store.pending(c) ?: return "none"
        val r = Api.call(c, mapOf("action" to "status", "id" to pd.id))
        if (!r.optBoolean("ok")) {
            if (r.optString("error") == "not found") Store.setPending(c, null)
            return "none"
        }
        val st = r.optString("status", "pending")
        val until = System.currentTimeMillis() + pd.minutes * 60_000L
        when (st) {
            "approved" -> {
                if (pd.type == "edit") Store.setEditUntil(c, until) else Store.setUnlockedUntil(c, until)
                Store.setPending(c, null)
            }
            "denied" -> Store.setPending(c, null)
        }
        return st
    }
}
