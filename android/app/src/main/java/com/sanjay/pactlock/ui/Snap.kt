package com.sanjay.pactlock.ui

import android.content.Context
import com.sanjay.pactlock.Store
import com.sanjay.pactlock.Tamper

/** Everything the screens show, read once per refresh. */
data class Snap(
    val pact: Boolean,
    val canEdit: Boolean,
    val editUntil: Long,
    val locked: List<String>,
    val unlockedUntil: Long,
    val pending: Store.Pending?,
    val a11y: Boolean,
    val admin: Boolean,
    val lastBeat: Long,
    val backendSet: Boolean,
    val partner: String,
) {
    val isUnlocked get() = unlockedUntil > System.currentTimeMillis()
    val beatHealthy get() = lastBeat > System.currentTimeMillis() - 60 * 60_000L

    companion object {
        fun read(c: Context) = Snap(
            pact = Store.pactActive(c),
            canEdit = Store.canEdit(c),
            editUntil = Store.editUntil(c),
            locked = Store.locked(c).sorted(),
            unlockedUntil = Store.unlockedUntil(c),
            pending = Store.pending(c),
            a11y = Tamper.a11yOn(c),
            admin = Tamper.adminOn(c),
            lastBeat = Store.lastBeat(c),
            backendSet = Store.backendUrl(c).isNotEmpty(),
            partner = Store.partner(c),
        )
    }
}
