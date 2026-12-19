package com.sanjay.pactlock.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sanjay.pactlock.Actions
import com.sanjay.pactlock.Store
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(snap: Snap, refresh: () -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf(Store.backendUrl(ctx)) }
    var key by remember { mutableStateOf(Store.appKey(ctx)) }
    var result by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var busy by remember { mutableStateOf(false) }
    BackHandler { onBack() }

    Column(Modifier.fillMaxSize().systemBarsPadding().imePadding().verticalScroll(rememberScrollState())) {
        ScreenHeader("Settings", onBack = onBack)
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel("Partner connection")
            Panel {
                if (!snap.canEdit) {
                    Text("Locked during the pact", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Request an edit window from the home screen to change where approvals go.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    OutlinedTextField(url, { url = it }, label = { Text("Server link") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(key, { key = it }, label = { Text("Key") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                    result?.let { (ok, msg) ->
                        Text(msg, style = MaterialTheme.typography.bodyMedium,
                            color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 12.dp))
                    }
                    Spacer(Modifier.height(16.dp))
                    PrimaryButton("Save and test", onClick = {
                        busy = true
                        scope.launch {
                            val err = Actions.connect(ctx, url, key)
                            result = if (err == null) true to "Connected. Approvals go to ${Store.partner(ctx).ifEmpty { "your partner" }}." else false to err
                            busy = false
                            refresh()
                        }
                    }, busy = busy)
                }
            }
            SectionLabel("About")
            Panel {
                Text("PactLock 0.2", style = MaterialTheme.typography.titleMedium)
                Text(
                    "PactLock can't make a phone impossible to unlock. Safe mode, a factory reset, or a laptop will get around it. What it does is make every way out visible to your partner.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
