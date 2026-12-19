package com.sanjay.pactlock

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.Toast

/** Checkbox list of every launchable app. Saves when you leave the screen. */
class AppPickerActivity : Activity() {
    private var apps: List<Pair<String, String>> = emptyList() // package to label
    private var list: ListView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Store.canEdit(this)) {
            Toast.makeText(this, "Locked during the pact. Request an edit window first.", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        title = "Tap the apps to lock"
        val pm = packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        apps = pm.queryIntentActivities(launcher, 0)
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .filter { it.first != packageName }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }

        val lv = ListView(this)
        lv.choiceMode = ListView.CHOICE_MODE_MULTIPLE
        lv.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_multiple_choice, apps.map { it.second })
        val current = Store.locked(this)
        apps.forEachIndexed { i, a -> if (a.first in current) lv.setItemChecked(i, true) }
        list = lv
        setContentView(lv)
    }

    override fun onPause() {
        super.onPause()
        val lv = list ?: return
        if (!Store.canEdit(this)) return // edit window closed while open
        val checked = lv.checkedItemPositions
        val chosen = apps.indices.filter { checked.get(it) }.map { apps[it].first }.toSet()
        Store.setLocked(this, chosen)
        Tamper.beatNow(this)
    }
}
