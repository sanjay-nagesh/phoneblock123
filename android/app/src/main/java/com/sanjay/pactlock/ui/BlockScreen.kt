package com.sanjay.pactlock.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sanjay.pactlock.Actions
import com.sanjay.pactlock.Format
import com.sanjay.pactlock.Store
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockScreen(pkg: String, onHome: () -> Unit, onOpen: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val label = remember(pkg) { Format.appLabel(ctx, pkg) }
    var pending by remember { mutableStateOf(Store.pending(ctx)) }
    var minutes by rememberSaveable { mutableIntStateOf(15) }
    var reason by rememberSaveable { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }

    LaunchedEffect(pkg) { if (Store.isUnlocked(ctx)) onOpen() }

    // Check for an answer every few seconds while a request is out.
    LaunchedEffect(pending?.id) {
        if (pending == null) return@LaunchedEffect
        while (true) {
            delay(4000)
            when (Actions.poll(ctx)) {
                "approved" -> {
                    pending = null
                    if (Store.isUnlocked(ctx)) onOpen()
                    break
                }
                "denied" -> {
                    pending = null
                    message = "Your partner said no this time."
                    break
                }
                "none" -> {
                    pending = null
                    break
                }
            }
        }
    }

    val waiting = pending != null
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(140.dp)) {
            if (waiting) PulseRing(88.dp, MaterialTheme.colorScheme.tertiary)
            AppIcon(pkg, 88.dp)
            Box(
                Modifier
                    .offset(x = 36.dp, y = 36.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.height(20.dp))
        Text("$label is locked", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            if (waiting) "Request sent. This screen opens $label the moment your partner says yes."
            else "You made a pact. To get in, ask your partner.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.weight(1f))

        AnimatedContent(targetState = waiting, label = "blockState") { isWaiting ->
            if (isWaiting) {
                Column(Modifier.fillMaxWidth()) {
                    Panel {
                        Text("Waiting for an answer", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${pending?.minutes ?: minutes} minutes requested. You can leave this screen. The answer is picked up in the background too.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(
                        onClick = { Store.setPending(ctx, null); pending = null },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    ) { Text("Withdraw request") }
                }
            } else {
                Column(Modifier.fillMaxWidth()) {
                    SectionLabel("How long do you need?")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 15, 30, 60).forEach { m ->
                            FilterChip(
                                selected = minutes == m,
                                onClick = { minutes = m },
                                label = { Text("$m min") },
                                shape = RoundedCornerShape(12.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = reason, onValueChange = { reason = it.take(200) },
                        placeholder = { Text("What's it for? (optional)") },
                        singleLine = true, shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    message?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 10.dp))
                    }
                    Spacer(Modifier.height(16.dp))
                    PrimaryButton(
                        "Ask for $minutes minutes",
                        onClick = {
                            sending = true
                            message = null
                            scope.launch {
                                val err = Actions.request(ctx, "unlock", minutes, reason.trim(), label)
                                sending = false
                                if (err != null) message = err else pending = Store.pending(ctx)
                            }
                        },
                        busy = sending,
                    )
                }
            }
        }
        TextButton(onClick = onHome, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text("Not now", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
