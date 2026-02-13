package com.marinov.mirrorscreensettings

import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.util.Log
import kotlinx.coroutines.*

class ScreenOffTileService : TileService() {

    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())
    private val tag = "ScreenOffTile"

    override fun onCreate() {
        super.onCreate()
        serviceScope.launch {
            delay(10)
            updateTileState()
        }
    }

    override fun onTileAdded() {
        super.onTileAdded()
        updateTileState()
    }

    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onStopListening() {
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()

        if (qsTile?.state == Tile.STATE_UNAVAILABLE) {
            updateTileState()
            serviceScope.launch {
                delay(10)
                performToggle()
            }
        } else {
            performToggle()
        }
    }

    private fun performToggle() {
        val previousState = qsTile?.state

        qsTile?.state = Tile.STATE_UNAVAILABLE
        qsTile?.updateTile()

        serviceScope.launch(Dispatchers.IO) {
            val wasScreenOn = RootUtils.isScreenOn(applicationContext) ?: run {
                val pm = applicationContext.getSystemService(PowerManager::class.java)
                pm.isInteractive
            }

            Log.d(tag, "wasScreenOn = $wasScreenOn")

            val toggleSuccess = RootUtils.toggleScreen(applicationContext)

            if (toggleSuccess) {
                if (wasScreenOn) {
                    // Tela desligou → desabilitar sensor Hall e iniciar monitoramento
                    RootUtils.disableHallSensor()
                    startHallMonitorService()
                } else {
                    // Tela ligou → habilitar sensor Hall e parar monitoramento
                    RootUtils.enableHallSensor()
                    stopHallMonitorService()
                }
            } else {
                Log.e(tag, "Falha ao alternar a tela")
            }

            delay(10)

            var isOn: Boolean? = null
            for (i in 1..3) {
                isOn = RootUtils.isScreenOn(applicationContext)
                if (isOn != null) break
                delay(50)
            }

            val newState = when (isOn) {
                true -> Tile.STATE_INACTIVE   // tela ligada → inativo
                false -> Tile.STATE_ACTIVE    // tela desligada → ativo
                null -> {
                    when (previousState) {
                        Tile.STATE_ACTIVE -> Tile.STATE_INACTIVE
                        Tile.STATE_INACTIVE -> Tile.STATE_ACTIVE
                        else -> Tile.STATE_UNAVAILABLE
                    }
                }
            }

            withContext(Dispatchers.Main) {
                qsTile?.state = newState
                qsTile?.updateTile()
            }
        }
    }

    private fun updateTileState() {
        serviceScope.launch(Dispatchers.IO) {
            val isOn = RootUtils.isScreenOn(applicationContext)
            val newState = when (isOn) {
                true -> Tile.STATE_INACTIVE
                false -> Tile.STATE_ACTIVE
                null -> {
                    val pm = applicationContext.getSystemService(PowerManager::class.java)
                    if (pm.isInteractive) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
                }
            }
            withContext(Dispatchers.Main) {
                qsTile?.state = newState
                qsTile?.updateTile()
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