package com.sanjay.pactlock

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Coroutine wrappers for the UI. Each returns an error message, or null on success. */
object Actions {
    suspend fun connect(c: Context, url: String, key: String): String? = withContext(Dispatchers.IO) {
        Store.setBackend(c, url, key)
        try {
            val r = Api.call(c, mapOf("action" to "ping"))
            when {
                !r.optBoolean("ok") -> if (r.optString("error") == "bad key") "That key doesn't match the one in the script." else r.optString("error", "Couldn't connect.")
                !r.optBoolean("partner") -> "Connected, but the script has no PARTNER_EMAIL yet."
                else -> {
                    Store.setPartner(c, r.optString("partnerHint", ""))
                    Tamper.beatNow(c)
                    null
                }
            }
        } catch (e: Exception) {
            e.message ?: "Couldn't connect."
        }
    }

    suspend fun request(c: Context, type: String, minutes: Int, reason: String, app: String): String? =
        withContext(Dispatchers.IO) {
            try {
                Requests.send(c, type, minutes, reason, app); null
            } catch (e: Exception) {
                "Couldn't send. ${e.message ?: ""}".trim()
            }
        }

    suspend fun poll(c: Context): String = withContext(Dispatchers.IO) {
        try { Requests.poll(c) } catch (e: Exception) { "pending" }
    }
}
