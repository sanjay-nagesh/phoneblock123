package com.sanjay.pactlock

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.LinearLayout
import android.widget.Toast
import kotlin.concurrent.thread

/** Setup and status screen. */
class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private val handler = Handler(Looper.getMainLooper())

    private val pollTask = object : Runnable {
        override fun run() {
            if (Store.pending(this@MainActivity) != null) {
                thread {
                    val st = try { Requests.poll(this@MainActivity) } catch (e: Exception) { "pending" }
                    if (st == "approved" || st == "denied" || st == "none") runOnUiThread { render() }
                }
            }
            handler.postDelayed(this, 5000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        root = Ui.column(this)
        setContentView(Ui.scroll(this, root))
    }

    override fun onResume() {
        super.onResume()
        HeartbeatWorker.schedule(this)
        render()
        handler.post(pollTask)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(pollTask)
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()

    private fun render() {
        root.removeAllViews()
        val canEdit = Store.canEdit(this)
        val pact = Store.pactActive(this)
        root.addView(Ui.title(this, "PactLock"))

        // 1. Backend
        root.addView(Ui.header(this, "1. Backend"))
        if (canEdit) {
            val url = Ui.input(this, "Apps Script URL (ends in /exec)", Store.backendUrl(this))
            val key = Ui.input(this, "APP_KEY", Store.appKey(this))
            root.addView(url)
            root.addView(key)
            root.addView(Ui.button(this, "Save and test") {
                Store.setBackend(this, url.text.toString(), key.text.toString())
                thread {
                    val msg = try {
                        val r = Api.call(this, mapOf("action" to "ping"))
                        when {
                            !r.optBoolean("ok") -> "Failed: " + r.optString("error")
                            !r.optBoolean("partner") -> "Connected, but PARTNER_EMAIL isn't set in the script."
                            else -> "Connected."
                        }
                    } catch (e: Exception) {
                        "Failed: ${e.message}"
                    }
                    runOnUiThread { toast(msg) }
                }
            })
        } else {
            root.addView(Ui.text(this, if (Store.backendUrl(this).isEmpty()) "Not set" else "Set (locked during the pact)"))
        }

        // 2. Accessibility
        val a11y = Tamper.a11yOn(this)
        root.addView(Ui.header(this, "2. Lock service: " + if (a11y) "ON" else "OFF"))
        if (!a11y) {
            root.addView(Ui.text(this, "Settings > Accessibility > Installed apps > PactLock > turn on. If it's greyed out, open App info > three dots > Allow restricted settings first."))
            root.addView(Ui.button(this, "Open Accessibility settings") {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            })
        }

        // 3. Uninstall protection
        val admin = Tamper.adminOn(this)
        root.addView(Ui.header(this, "3. Uninstall protection: " + if (admin) "ON" else "OFF"))
        if (!admin) {
            root.addView(Ui.button(this, "Turn on") {
                startActivity(
                    Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                        .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, Tamper.adminComponent(this))
                        .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Stops PactLock from being uninstalled until this is turned off, and turning it off emails your partner.")
                )
            })
        }

        // 4. Apps
        root.addView(Ui.header(this, "4. Locked apps: ${Store.locked(this).size}"))
        if (canEdit) root.addView(Ui.button(this, "Choose apps") {
            startActivity(Intent(this, AppPickerActivity::class.java))
        })

        // Unlock state
        if (Store.isUnlocked(this)) {
            root.addView(Ui.text(this, "Apps unlocked until ${Ui.time(Store.unlockedUntil(this))}."))
            root.addView(Ui.button(this, "Lock again now") {
                Store.setUnlockedUntil(this, 0)
                render()
            })
        }

        // 5. Pact
        root.addView(Ui.header(this, "5. Pact: " + if (pact) "ACTIVE" else "not started"))
        if (!pact) {
            root.addView(Ui.text(this, "Once started, changing apps, the backend, or ending the pact needs your partner's approval, and tampering emails them."))
            root.addView(Ui.button(this, "Start pact") {
                when {
                    Store.backendUrl(this).isEmpty() -> toast("Set up the backend first.")
                    !Tamper.a11yOn(this) -> toast("Turn on the lock service first.")
                    Store.locked(this).isEmpty() -> toast("Choose at least one app.")
                    else -> {
                        Store.setPactActive(this, true)
                        Store.setEditUntil(this, 0)
                        Tamper.beatNow(this)
                        render()
                    }
                }
            })
        } else if (canEdit) {
            root.addView(Ui.text(this, "Edit window open until ${Ui.time(Store.editUntil(this))}."))
            root.addView(Ui.button(this, "End pact") {
                Store.setPactActive(this, false)
                Tamper.beatNow(this)
                render()
            })
        } else {
            val pd = Store.pending(this)
            if (pd == null) {
                root.addView(Ui.button(this, "Ask partner for a 10 min edit window") {
                    thread {
                        val err = try {
                            Requests.send(this, "edit", 10, "Wants to change PactLock settings", ""); null
                        } catch (e: Exception) {
                            e.message
                        }
                        runOnUiThread {
                            if (err != null) toast("Couldn't send: $err")
                            render()
                        }
                    }
                })
            }
        }

        Store.pending(this)?.let {
            root.addView(Ui.header(this, "Waiting on partner"))
            root.addView(Ui.text(this, if (it.type == "edit") "Edit window request sent." else "Unlock request for ${it.app} (${it.minutes} min) sent."))
        }
    }
}
