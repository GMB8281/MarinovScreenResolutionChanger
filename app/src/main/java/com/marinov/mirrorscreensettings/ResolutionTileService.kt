package com.marinov.mirrorscreensettings

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.TileService

class ResolutionTileService : TileService() {

    override fun onClick() {
        super.onClick()

        // Cria a Intent para abrir a MainActivity
        val intent = Intent(this, MainActivity::class.java).apply {
            // FLAG_ACTIVITY_NEW_TASK é obrigatória para iniciar Activity de fora de outra Activity
            // FLAG_ACTIVITY_CLEAR_TOP garante que o diálogo apareça em uma instância limpa
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("OPEN_DIALOG", true)
        }

        // A partir do Android 14 (API 34/UPSIDE_DOWN_CAKE), o método startActivityAndCollapse(Intent)
        // lança UnsupportedOperationException se o app estiver em background ou fechado.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // No Android 14+, usamos obrigatoriamente o PendingIntent para evitar a Exception
            startActivityAndCollapse(pendingIntent)
        } else {
            // Para versões anteriores ao Android 14 (API 33 para baixo)
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}