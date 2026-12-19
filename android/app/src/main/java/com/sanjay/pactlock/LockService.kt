package com.sanjay.pactlock

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent

/** Sees which app comes to the front and covers locked ones with BlockActivity. */
class LockService : AccessibilityService() {
    private var lastBlockAt = 0L

    override fun onServiceConnected() {
        HeartbeatWorker.schedule(this)
        Tamper.beatNow(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (pkg == packageName) return
        if (pkg !in Store.locked(this)) return
        if (Store.isUnlocked(this)) return

        val t = SystemClock.elapsedRealtime()
        if (t - lastBlockAt < 1500) return
        lastBlockAt = t

        performGlobalAction(GLOBAL_ACTION_HOME)
        startActivity(
            Intent(this, BlockActivity::class.java)
                .putExtra(BlockActivity.EXTRA_PKG, pkg)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        )
    }

    override fun onInterrupt() {}
}
