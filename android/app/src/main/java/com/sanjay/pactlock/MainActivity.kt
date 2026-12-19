package com.sanjay.pactlock

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.sanjay.pactlock.ui.AppPickerScreen
import com.sanjay.pactlock.ui.HomeScreen
import com.sanjay.pactlock.ui.OnboardingScreen
import com.sanjay.pactlock.ui.PactTheme
import com.sanjay.pactlock.ui.SettingsScreen
import com.sanjay.pactlock.ui.Snap

class MainActivity : ComponentActivity() {
    // Bumped on every resume so screens re-read permission state after visiting Settings.
    private val resumes = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            PactTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    PactApp(resumes.intValue)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        HeartbeatWorker.schedule(this)
        resumes.intValue++
    }
}

@Composable
private fun PactApp(resumeTick: Int) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val snap = remember(resumeTick, tick) { Snap.read(ctx) }
    val refresh: () -> Unit = { tick++ }

    var screen by rememberSaveable { mutableStateOf(if (Store.onboarded(ctx)) "home" else "onboarding") }
    var pickerReturn by rememberSaveable { mutableStateOf("home") }
    var setupStep by rememberSaveable { mutableIntStateOf(0) }

    Crossfade(targetState = screen, label = "screen") { s ->
        when (s) {
            "onboarding" -> OnboardingScreen(
                snap, setupStep, { setupStep = it }, refresh,
                openPicker = { pickerReturn = "onboarding"; screen = "picker" },
                done = { Store.setOnboarded(ctx, true); refresh(); screen = "home" },
            )
            "picker" -> AppPickerScreen(onDone = { refresh(); screen = pickerReturn })
            "settings" -> SettingsScreen(snap, refresh, onBack = { screen = "home" })
            else -> HomeScreen(
                snap, refresh,
                openPicker = { pickerReturn = "home"; screen = "picker" },
                openSettings = { screen = "settings" },
            )
        }
    }
}
