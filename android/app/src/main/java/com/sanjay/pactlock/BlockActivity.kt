package com.sanjay.pactlock

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import kotlin.concurrent.thread

/** Full-screen "this app is locked" page with the unlock request flow. */
class BlockActivity : Activity() {
    companion object { const val EXTRA_PKG = "pkg" }

    private val handler = Handler(Looper.getMainLooper())
    private var pkg = ""
    private lateinit var titleView: TextView
    private lateinit var status: TextView
    private lateinit var minutes: EditText
    private lateinit var reason: EditText
    private lateinit var send: Button

    private val pollTask = object : Runnable {
        override fun run() {
            poll()
            handler.postDelayed(this, 5000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = Ui.column(this)
        titleView = Ui.title(this, "")
        status = Ui.text(this, "")
        minutes = Ui.input(this, "Minutes (1-240)", "15", numeric = true)
        reason = Ui.input(this, "Reason for your partner (optional)")
        send = Ui.button(this, "Ask partner to unlock") { request() }
        root.addView(titleView)
        root.addView(status)
        root.addView(Ui.header(this, "How long?"))
        root.addView(minutes)
        root.addView(reason)
        root.addView(send)
        root.addView(Ui.button(this, "Never mind, go home") { goHome() })
        setContentView(Ui.scroll(this, root))
        readIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readIntent(intent)
    }

    private fun readIntent(i: Intent?) {
        pkg = i?.getStringExtra(EXTRA_PKG) ?: pkg
        titleView.text = "${Ui.appLabel(this, pkg)} is locked"
        refresh()
    }

    override fun onResume() {
        super.onResume()
        refresh()
        handler.post(pollTask)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(pollTask)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() = goHome()

    private fun refresh() {
        if (Store.isUnlocked(this)) {
            openApp()
            return
        }
        val pd = Store.pending(this)
        if (pd != null) {
            status.text = if (pd.type == "edit")
                "Waiting for your partner to approve a settings change..."
            else
                "Waiting for your partner to approve ${pd.minutes} min. This page updates by itself."
            send.isEnabled = false
        } else {
            status.text = "Your partner gets an email with Approve and Deny buttons."
            send.isEnabled = true
        }
    }

    private fun request() {
        val m = (minutes.text.toString().toIntOrNull() ?: 15).coerceIn(1, 240)
        val r = reason.text.toString().trim()
        val label = Ui.appLabel(this, pkg)
        send.isEnabled = false
        status.text = "Sending..."
        thread {
            val err = try {
                Requests.send(this, "unlock", m, r, label); null
            } catch (e: Exception) {
                e.message ?: "unknown error"
            }
            runOnUiThread {
                if (err != null) {
                    status.text = "Couldn't send: $err"
                    send.isEnabled = true
                } else refresh()
            }
        }
    }

    private fun poll() {
        if (Store.pending(this) == null) return
        thread {
            val st = try { Requests.poll(this) } catch (e: Exception) { "pending" }
            runOnUiThread {
                when (st) {
                    "approved" -> refresh()
                    "denied" -> {
                        status.text = "Your partner said no."
                        send.isEnabled = true
                    }
                }
            }
        }
    }

    private fun openApp() {
        val launch = packageManager.getLaunchIntentForPackage(pkg)
        finish()
        if (launch != null) startActivity(launch)
    }

    private fun goHome() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }
}
