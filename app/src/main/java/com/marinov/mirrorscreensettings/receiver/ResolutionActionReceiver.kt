package com.marinov.mirrorscreensettings.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.marinov.mirrorscreensettings.utils.RootUtils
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