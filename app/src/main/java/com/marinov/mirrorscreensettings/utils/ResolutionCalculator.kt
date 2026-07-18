package com.marinov.mirrorscreensettings.utils

import android.content.Context
import android.util.Log
import kotlin.math.roundToInt

object ResolutionCalculator {

    private const val TAG = "ResCalc"

    data class NativeResolution(val width: Int, val height: Int)

    /**
     * Obtém a resolução FÍSICA real do dispositivo usando `wm size` via root.
     * Isso sempre retorna a resolução nativa, independente de qualquer `wm size` aplicado.
     */
    fun getNativeResolution(): NativeResolution? {
        val output = RootUtils.runCommandWithOutputPublic("wm size")
        if (output.isNullOrBlank()) {
            Log.e(TAG, "wm size retornou vazio")
            return null
        }

        Log.d(TAG, "wm size output: $output")

        // Parseia "Physical size: 1080x2400"
        val regex = "Physical size:\\s*(\\d+)x(\\d+)".toRegex(RegexOption.IGNORE_CASE)
        val match = regex.find(output)

        return if (match != null) {
            val w = match.groupValues[1].toIntOrNull()
            val h = match.groupValues[2].toIntOrNull()
            if (w != null && h != null) {
                Log.d(TAG, "Resolução nativa detectada: ${w}x${h}")
                NativeResolution(w, h)
            } else {
                Log.e(TAG, "Falha ao parsear dimensões: $output")
                null
            }
        } else {
            Log.e(TAG, "Não encontrou 'Physical size' em: $output")
            null
        }
    }

    /**
     * Calcula a resolução para a proporção desejada.
     *
     * Regra:
     * - Mantém a MENOR dimensão da resolução física
     * - Calcula a MAIOR dimensão pela proporção
     * - Arredonda para o número par mais próximo
     * - Mantém a orientação original (WxH se W<H, WxH se W>H)
     */
    fun buildCommand(native: NativeResolution, ratioW: Int, ratioH: Int): String {
        val w = native.width
        val h = native.height
        val minDim = minOf(w, h)

        val calculated = roundToEven(minDim * ratioW.toDouble() / ratioH.toDouble())

        // IMPORTANTE: Sem espaços entre os números!
        val sizeStr = if (w <= h) {
            // Portrait: mantém W, recalcula H
            "${w}x${calculated}"
        } else {
            // Landscape: mantém H, recalcula W
            "${calculated}x${h}"
        }

        val command = "wm size $sizeStr"
        Log.d(TAG, "Comando gerado: $command")
        return command
    }

    private fun roundToEven(value: Double): Int {
        return (value / 2.0).roundToInt() * 2
    }
}