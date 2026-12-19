package com.sanjay.pactlock.ui

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sanjay.pactlock.Store
import com.sanjay.pactlock.Tamper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class AppEntry(val pkg: String, val label: String)

private fun loadApps(c: Context): List<AppEntry> {
    val pm = c.packageManager
    val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    @Suppress("DEPRECATION")
    return pm.queryIntentActivities(launcher, 0)
        .map { AppEntry(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
        .filter { it.pkg != c.packageName }
        .distinctBy { it.pkg }
        .sortedBy { it.label.lowercase() }
}

@Composable
fun AppPickerScreen(onDone: () -> Unit) {
    val ctx = LocalContext.current
    val initial = remember { Store.locked(ctx) }
    val selected = remember { mutableStateListOf<String>().apply { addAll(initial) } }
    var query by remember { mutableStateOf("") }
    val apps by produceState<List<AppEntry>?>(initialValue = null) {
        // Already-locked apps first, then A to Z. Order is fixed while you scroll.
        value = withContext(Dispatchers.IO) { loadApps(ctx).sortedByDescending { it.pkg in initial } }
    }

    fun save() {
        if (Store.canEdit(ctx)) {
            Store.setLocked(ctx, selected.toSet())
            Tamper.beatNow(ctx)
        }
        onDone()
    }
    BackHandler { save() }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        ScreenHeader("Choose apps", onBack = { save() })
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            placeholder = { Text("Search apps") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true, shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        )
        val list = apps
        if (list == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            val shown = if (query.isBlank()) list else list.filter { it.label.contains(query.trim(), ignoreCase = true) }
            LazyColumn(Modifier.weight(1f)) {
                items(shown, key = { it.pkg }) { app ->
                    val on = app.pkg in selected
                    val toggle = { if (on) selected.remove(app.pkg) else selected.add(app.pkg); Unit }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable(onClick = toggle).padding(horizontal = 20.dp, vertical = 10.dp),
                    ) {
                        AppIcon(app.pkg, 40.dp)
                        Spacer(Modifier.width(14.dp))
                        Text(app.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Switch(checked = on, onCheckedChange = { toggle() })
                    }
                }
            }
        }
        Surface(color = MaterialTheme.colorScheme.background, shadowElevation = 8.dp) {
            PrimaryButton(
                when (selected.size) { 0 -> "Done"; 1 -> "Lock 1 app"; else -> "Lock ${selected.size} apps" },
                { save() },
                modifier = Modifier.navigationBarsPadding().padding(20.dp),
            )
        }
    }
}
