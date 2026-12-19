package com.sanjay.pactlock.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.sanjay.pactlock.Actions
import com.sanjay.pactlock.Store
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(snap: Snap, step: Int, setStep: (Int) -> Unit, refresh: () -> Unit, openPicker: () -> Unit, done: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Text("STEP ${step + 1} OF 4", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LinearProgressIndicator(
            progress = { (step + 1) / 4f },
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(4.dp).clip(RoundedCornerShape(2.dp)),
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
        Spacer(Modifier.height(32.dp))
        when (step) {
            0 -> IntroStep { setStep(1) }
            1 -> ConnectStep { refresh(); setStep(2) }
            2 -> PermissionStep(snap, back = { setStep(1) }) { setStep(3) }
            else -> AppsStep(snap, openPicker, back = { setStep(2) }, done = done)
        }
    }
}

@Composable
private fun StepTitle(title: String, body: String) {
    Text(title, style = MaterialTheme.typography.headlineLarge)
    Spacer(Modifier.height(12.dp))
    Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(28.dp))
}

@Composable
private fun ColumnScope.IntroStep(next: () -> Unit) {
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        StepTitle(
            "Hand someone the key.",
            "PactLock locks the apps you lose time to. Getting back in takes a yes from a person you trust, by email, from any phone."
        )
        Panel {
            Point("You pick the apps", "Instagram, TikTok, whatever pulls you in.")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Point("They approve unlocks", "One tap in an email. No app needed on their side.")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Point("No quiet exits", "Switching the lock off or removing the app tells them.")
        }
    }
    PrimaryButton("Get started", next)
}

@Composable
private fun Point(title: String, body: String) {
    Column(Modifier.padding(vertical = 10.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ColumnScope.ConnectStep(next: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var url by rememberSaveable { mutableStateOf(Store.backendUrl(ctx)) }
    var key by rememberSaveable { mutableStateOf(Store.appKey(ctx)) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        StepTitle(
            "Connect your partner",
            "Your partner sets up the free approval server and sends you two things: a link and a key. The setup guide is in the README."
        )
        OutlinedTextField(
            value = url, onValueChange = { url = it; error = null },
            label = { Text("Server link") }, placeholder = { Text("https://script.google.com/…/exec") },
            singleLine = true, shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = key, onValueChange = { key = it; error = null },
            label = { Text("Key") }, singleLine = true, shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 12.dp))
        }
    }
    PrimaryButton(
        "Connect",
        onClick = {
            busy = true
            scope.launch {
                error = Actions.connect(ctx, url, key)
                busy = false
                if (error == null) next()
            }
        },
        enabled = url.isNotBlank() && key.isNotBlank(),
        busy = busy,
    )
}

@Composable
private fun ColumnScope.PermissionStep(snap: Snap, back: () -> Unit, next: () -> Unit) {
    val ctx = LocalContext.current
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        StepTitle("Two permissions", "These are what make the lock hold. Read what each one does before you allow it.")
        // Prominent disclosure for the Accessibility API (required by Google Play).
        Panel {
            Text("Lock service", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                "PactLock uses Android's Accessibility service to see which app is opening, so it can cover the ones you locked. " +
                    "It reads only the app's name. It never reads what's on your screen, what you type, or your messages, and nothing about your app use leaves your phone.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            CheckRow(
                if (snap.a11y) "Allowed" else "Not allowed yet",
                if (snap.a11y) "The lock is active." else "Settings > Accessibility > PactLock. If it's greyed out: App info > ⋮ > Allow restricted settings.",
                snap.a11y, if (snap.a11y) null else "I agree, open",
            ) { Intents.openAccessibility(ctx) }
        }
        Spacer(Modifier.height(12.dp))
        Panel {
            Text("Uninstall protection", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                "Makes Android refuse to uninstall PactLock until this is turned off, and turning it off emails your partner first. Recommended.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            CheckRow(
                if (snap.admin) "On" else "Off",
                if (snap.admin) "PactLock can't be removed quietly." else "You can turn this on later.",
                snap.admin, if (snap.admin) null else "Turn on",
            ) { Intents.enableAdmin(ctx) }
        }
    }
    PrimaryButton("Continue", next, enabled = snap.a11y)
    TextButton(onClick = back, modifier = Modifier.fillMaxWidth()) { Text("Back") }
}

@Composable
private fun ColumnScope.AppsStep(snap: Snap, openPicker: () -> Unit, back: () -> Unit, done: () -> Unit) {
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.Top) {
        StepTitle("Pick what to lock", "Start with the two or three apps that cost you the most time. You can change this until you start the pact.")
        Panel {
            if (snap.locked.isEmpty()) {
                Text("No apps chosen yet.", style = MaterialTheme.typography.bodyLarge)
            } else {
                IconStrip(snap.locked, max = 6, size = 44.dp)
                Spacer(Modifier.height(10.dp))
                Text("${snap.locked.size} app${if (snap.locked.size == 1) "" else "s"} selected", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(14.dp))
            SecondaryButton(if (snap.locked.isEmpty()) "Choose apps" else "Change apps", openPicker)
        }
    }
    PrimaryButton("Finish setup", done, enabled = snap.locked.isNotEmpty())
    TextButton(onClick = back, modifier = Modifier.fillMaxWidth()) { Text("Back") }
}
