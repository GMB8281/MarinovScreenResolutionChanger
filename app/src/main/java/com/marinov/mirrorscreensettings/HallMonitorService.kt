package com.marinov.mirrorscreensettings

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat

class HallMonitorService : Service() {

    private val tag = "HallMonitorService"
    private val channelId = "hall_monitor_channel"
    private val notificationId = 1001

    // Receiver para ambos os eventos de tela (ligar e desligar)
    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_ON -> {
                    Log.d(tag, "Tela ligada manualmente, reabilitando sensor Hall e parando serviço")
                }
                Intent.ACTION_SCREEN_OFF -> {
                    Log.d(tag, "Tela desligada manualmente, reabilitando sensor Hall e parando serviço")
                }
            }
            // Em ambos os casos, garantimos que o sensor Hall seja reabilitado
            RootUtils.enableHallSensor()
            stopSelf()
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForegroundServiceWithType()
        registerReceiver(screenStateReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        })
        Log.d(tag, "Serviço iniciado, monitorando tela")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(screenStateReceiver)
        Log.d(tag, "Serviço destruído")
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Monitor da Capa Magnética",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Monitora quando a tela é ligada ou desligada manualmente"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun startForegroundServiceWithType() {
        val notification = createNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // Android 14+: exigido tipo de serviço em primeiro plano
            startForeground(notificationId, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(notificationId, notification)
        }
    }

    private fun createNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("Controle da Capa Ativo")
            .setContentText("A capa magnética está sendo ignorada enquanto a tela está desligada.")
            .setSmallIcon(android.R.drawable.ic_lock_idle_low_battery) // substitua por um ícone próprio se desejar
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}