package com.sanjay.pactlock

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent

/**
 * While this is active, Android refuses to uninstall PactLock.
 * Turning it off (the only way to uninstall) emails the partner.
 */
class AdminReceiver : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        Tamper.alert(context, "admin_disable_requested")
        return "Your partner gets an email if you turn this off."
    }

    override fun onDisabled(context: Context, intent: Intent) {
        Tamper.alert(context, "admin_disabled")
    }
}
