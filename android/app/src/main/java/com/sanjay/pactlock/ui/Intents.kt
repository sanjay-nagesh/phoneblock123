package com.sanjay.pactlock.ui

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.sanjay.pactlock.Tamper

object Intents {
    fun openAccessibility(c: Context) {
        c.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun enableAdmin(c: Context) {
        c.startActivity(
            Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, Tamper.adminComponent(c))
                .putExtra(
                    DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "While this is on, PactLock can't be uninstalled. Turning it off emails your partner first."
                )
        )
    }
}
