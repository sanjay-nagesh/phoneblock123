package com.sanjay.pactlock

import android.content.Context
import android.content.SharedPreferences

/** Everything the app remembers, in one SharedPreferences file. */
object Store {
    private fun p(c: Context): SharedPreferences =
        c.applicationContext.getSharedPreferences("pact", Context.MODE_PRIVATE)

    private fun now() = System.currentTimeMillis()

    fun backendUrl(c: Context): String = p(c).getString("url", "")!!.trim()
    fun appKey(c: Context): String = p(c).getString("key", "")!!.trim()
    fun setBackend(c: Context, url: String, key: String) =
        p(c).edit().putString("url", url.trim()).putString("key", key.trim()).apply()

    fun locked(c: Context): Set<String> = p(c).getStringSet("locked", emptySet())!!.toSet()
    fun setLocked(c: Context, s: Set<String>) = p(c).edit().putStringSet("locked", HashSet(s)).apply()

    fun pactActive(c: Context) = p(c).getBoolean("pact", false)
    fun setPactActive(c: Context, v: Boolean) = p(c).edit().putBoolean("pact", v).apply()

    fun unlockedUntil(c: Context) = p(c).getLong("unlockUntil", 0L)
    fun setUnlockedUntil(c: Context, t: Long) = p(c).edit().putLong("unlockUntil", t).apply()
    fun isUnlocked(c: Context) = now() < unlockedUntil(c)

    fun editUntil(c: Context) = p(c).getLong("editUntil", 0L)
    fun setEditUntil(c: Context, t: Long) = p(c).edit().putLong("editUntil", t).apply()
    /** Settings can be changed freely before a pact, and only in an approved window during one. */
    fun canEdit(c: Context) = !pactActive(c) || now() < editUntil(c)

    fun onboarded(c: Context) = p(c).getBoolean("onboarded", false)
    fun setOnboarded(c: Context, v: Boolean) = p(c).edit().putBoolean("onboarded", v).apply()

    /** Last time a heartbeat reached the backend. */
    fun lastBeat(c: Context) = p(c).getLong("lastBeat", 0L)
    fun setLastBeat(c: Context, t: Long) = p(c).edit().putLong("lastBeat", t).apply()

    /** Masked partner email from the backend, e.g. "j•••@gmail.com". */
    fun partner(c: Context): String = p(c).getString("partner", "")!!
    fun setPartner(c: Context, v: String) = p(c).edit().putString("partner", v).apply()

    data class Pending(val id: String, val type: String, val minutes: Int, val app: String)

    fun pending(c: Context): Pending? {
        val sp = p(c)
        val id = sp.getString("pid", null) ?: return null
        return Pending(id, sp.getString("ptype", "unlock")!!, sp.getInt("pmin", 15), sp.getString("papp", "")!!)
    }

    fun setPending(c: Context, pd: Pending?) {
        val e = p(c).edit()
        if (pd == null) e.remove("pid").remove("ptype").remove("pmin").remove("papp")
        else e.putString("pid", pd.id).putString("ptype", pd.type).putInt("pmin", pd.minutes).putString("papp", pd.app)
        e.apply()
    }
}
