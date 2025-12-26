package com.marinov.mirrorscreensettings

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ResolutionActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val command = intent.getStringExtra("EXTRA_COMMAND") ?: return
        CoroutineScope(Dispatchers.IO).launch {
            RootUtils.runCommand(command)
        }
    }
}