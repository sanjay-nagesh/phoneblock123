package com.sanjay.pactlock.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sanjay.pactlock.Actions
import com.sanjay.pactlock.Format
import com.sanjay.pactlock.Store
import com.sanjay.pactlock.Tamper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(snap: Snap, refresh: () -> Unit, openPicker: () -> Unit, openSettings: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var note by remember { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }

    // While a request is out, check for an answer every few seconds.
    LaunchedEffect(snap.pending?.id) {
        if (snap.pending == null) return@LaunchedEffect
        while (Store.pending(ctx) != null) {
            delay(5000)
            val st = Actions.poll(ctx)
            if (st != "pending") refresh()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(bottom = 24.dp),
    ) {
        ScreenHeader("PactLock") {
            IconButton(onClick = openSettings) { Icon(Icons.Filled.Settings, contentDescription = "Settings") }
        }
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Hero(snap) {
                Store.setPactActive(ctx, true)
                Store.setEditUntil(ctx, 0)
                Tamper.beatNow(ctx)
                refresh()
            }

            snap.pending?.let { pd ->
                Panel(color = MaterialTheme.colorScheme.tertiaryContainer) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.tertiary)
                        Spacer(Modifier.width(12.dp))
                        Text("Waiting on your partner", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (pd.type == "edit") "You asked for a ${pd.minutes}-minute window to change settings."
                        else "You asked for ${pd.minutes} minutes on ${pd.app.ifEmpty { "a locked app" }}.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    TextButton(onClick = { Store.setPending(ctx, null); refresh() }, modifier = Modifier.padding(top = 4.dp)) {
                        Text("Withdraw request")
                    }
                }
            }

            if (snap.isUnlocked) {
                Panel {
                    Text("Unlocked until ${Format.time(snap.unlockedUntil)}", style = MaterialTheme.typography.titleMedium)
                    Text("Your partner approved this. Done early? Lock up again.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    SecondaryButton("Lock now", { Store.setUnlockedUntil(ctx, 0); refresh() })
                }
            }

            SectionLabel("Locked apps")
            Panel {
                if (snap.locked.isEmpty()) {
                    Text("Nothing locked yet.", style = MaterialTheme.typography.bodyLarge)
                } else {
                    IconStrip(snap.locked, max = 6, size = 40.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        snap.locked.take(3).joinToString(", ") { Format.appLabel(ctx, it) } +
                            if (snap.locked.size > 3) " and ${snap.locked.size - 3} more" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(12.dp))
                if (snap.canEdit) SecondaryButton(if (snap.locked.isEmpty()) "Choose apps" else "Change apps", openPicker)
                else Text("Changing this list needs your partner's approval.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            SectionLabel("Safeguards")
            Panel {
                CheckRow(
                    "Lock service", if (snap.a11y) "Watching for locked apps" else "Off. Locked apps open freely.",
                    snap.a11y, if (snap.a11y) null else "Turn on",
                ) { Intents.openAccessibility(ctx) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                CheckRow(
                    "Uninstall protection", if (snap.admin) "PactLock can't be removed quietly" else "Off. The app can be uninstalled.",
                    snap.admin, if (snap.admin) null else "Turn on",
                ) { Intents.enableAdmin(ctx) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                CheckRow(
                    "Check-in", "Last reached your partner's server ${Format.ago(snap.lastBeat)}",
                    snap.beatHealthy,
                )
            }

            if (snap.pact) {
                SectionLabel("Pact")
                Panel {
                    if (snap.canEdit) {
                        Text("Settings unlocked until ${Format.time(snap.editUntil)}", style = MaterialTheme.typography.titleMedium)
                        Text("Change your apps now. Ending the pact also emails your partner.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        SecondaryButton("End pact", { Store.setPactActive(ctx, false); Tamper.beatNow(ctx); refresh() })
                    } else {
                        Text("Settings are locked", style = MaterialTheme.typography.titleMedium)
                        Text("Ask your partner for a 10-minute window to change apps or end the pact.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }
                        Spacer(Modifier.height(12.dp))
                        PrimaryButton(
                            "Request edit window",
                            onClick = {
                                sending = true
                                scope.launch {
                                    note = Actions.request(ctx, "edit", 10, "Wants to change PactLock settings", "")
                                    sending = false
                                    refresh()
                                }
                            },
                            enabled = snap.pending == null,
                            busy = sending,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Hero(snap: Snap, onStart: () -> Unit) {
    val active = snap.pact
    val ready = snap.backendSet && snap.a11y && snap.locked.isNotEmpty()
    Panel(color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(48.dp).clip(CircleShape)
                    .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.Lock, contentDescription = null,
                    tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(if (active) "Pact active" else "Pact not started", style = MaterialTheme.typography.headlineMedium)
                val sub = when {
                    snap.partner.isNotEmpty() -> "Approvals go to ${snap.partner}"
                    snap.backendSet -> "Connected to your partner"
                    else -> "Not connected yet"
                }
                Text(sub, style = MaterialTheme.typography.bodyMedium, color = LocalContentColor.current.copy(alpha = 0.72f))
            }
        }
        if (!active) {
            Spacer(Modifier.height(16.dp))
            Text(
                "Once you start, changing your locked apps needs your partner's approval, and switching the lock off emails them.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            PrimaryButton("Start pact", onStart, enabled = ready)
            if (!ready) {
                Text(
                    when {
                        !snap.backendSet -> "Connect to your partner in Settings first."
                        !snap.a11y -> "Turn on the lock service below first."
                        else -> "Choose at least one app first."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
            }
        }
    }
}
