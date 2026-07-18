package com.marinov.mirrorscreensettings.tile

import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.service.quicksettings.TileService
import android.util.Log
import com.marinov.mirrorscreensettings.service.HallMonitorService
import com.marinov.mirrorscreensettings.utils.RootUtils
import kotlinx.coroutines.*

class ScreenOffTileService : TileService() {

    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())
    private val tag = "ScreenOffTile"

    override fun onClick() {
        super.onClick()
        performToggle()
    }

    private fun performToggle() {
        serviceScope.launch(Dispatchers.IO) {
            val wasScreenOn = RootUtils.isScreenOn(applicationContext) ?: run {
                val pm = applicationContext.getSystemService(PowerManager::class.java)
                pm.isInteractive
            }
            Log.d(tag, "wasScreenOn = $wasScreenOn")

            val toggleSuccess = RootUtils.toggleScreen(applicationContext)

            if (toggleSuccess) {
                if (wasScreenOn) {
                    RootUtils.disableHallSensor()
                    startHallMonitorService()
                } else {
                    RootUtils.enableHallSensor()
                    stopHallMonitorService()
                }
            } else {
                Log.e(tag, "Falha ao alternar a tela")
            }
        }
    }

    private fun startHallMonitorService() {
        val intent = Intent(applicationContext, HallMonitorService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }

    private fun stopHallMonitorService() {
        val intent = Intent(applicationContext, HallMonitorService::class.java)
        stopService(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}