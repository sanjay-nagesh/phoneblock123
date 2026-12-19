package com.sanjay.pactlock

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.sanjay.pactlock.ui.BlockScreen
import com.sanjay.pactlock.ui.PactTheme

/** Full-screen lock page shown over a locked app. Always dark. */
class BlockActivity : ComponentActivity() {
    companion object { const val EXTRA_PKG = "pkg" }

    private var pkg by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        pkg = intent.getStringExtra(EXTRA_PKG) ?: ""
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = goHome()
        })
        setContent {
            PactTheme(dark = true) {
                key(pkg) { BlockScreen(pkg, onHome = ::goHome, onOpen = ::openApp) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pkg = intent.getStringExtra(EXTRA_PKG) ?: pkg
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
