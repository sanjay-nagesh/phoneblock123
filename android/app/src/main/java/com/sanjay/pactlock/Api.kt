package com.sanjay.pactlock

import android.content.Context
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Talks to the Apps Script web app. Everything is a GET, because Apps Script redirects POSTs. */
object Api {
    fun call(c: Context, params: Map<String, String>): JSONObject {
        val base = Store.backendUrl(c)
        if (!base.startsWith("https://")) throw IOException("Backend URL not set")
        val all = params + ("key" to Store.appKey(c))
        val query = all.entries.joinToString("&") {
            URLEncoder.encode(it.key, "UTF-8") + "=" + URLEncoder.encode(it.value, "UTF-8")
        }
        val url = URL(base + (if (base.contains("?")) "&" else "?") + query)
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 20_000
        conn.instanceFollowRedirects = true
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            return try {
                JSONObject(body)
            } catch (e: Exception) {
                throw IOException("Backend did not return JSON. Check the URL ends in /exec and access is Anyone.")
            }
        } finally {
            conn.disconnect()
        }
    }
}
