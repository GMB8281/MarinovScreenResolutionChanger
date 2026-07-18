package com.marinov.mirrorscreensettings.utils

import android.content.Context
import android.os.PowerManager
import android.util.Log
import java.io.*

object RootUtils {

    private const val TAG = "RootUtils"
    private const val PREFS_NAME = "backlight_prefs"
    private const val KEY_LAST_BRIGHTNESS = "last_brightness"

    fun isRootAvailable(): Boolean = runCommand("echo root_check")

    fun runCommand(command: String): Boolean {
        var process: Process? = null
        var os: DataOutputStream? = null
        var errorStream: BufferedReader? = null
        return try {
            process = Runtime.getRuntime().exec("su")
            os = DataOutputStream(process.outputStream)
            errorStream = BufferedReader(InputStreamReader(process.errorStream))

            os.writeBytes("$command\n")
            os.writeBytes("exit\n")
            os.flush()

            val exitCode = process.waitFor()

            // Captura erros se houver
            if (exitCode != 0) {
                val errorOutput = StringBuilder()
                var line: String?
                while (errorStream.readLine().also { line = it } != null) {
                    errorOutput.append(line).append("\n")
                }
                Log.e(TAG, "runCommand FAILED: $command -> exitCode=$exitCode, error=${errorOutput.toString().trim()}")
            } else {
                Log.d(TAG, "runCommand SUCCESS: $command -> exitCode=$exitCode")
            }

            exitCode == 0
        } catch (e: Exception) {
            Log.e(TAG, "runCommand exception", e)
            false
        } finally {
            try { os?.close() } catch (_: Exception) {}
            try { errorStream?.close() } catch (_: Exception) {}
            try { process?.destroy() } catch (_: Exception) {}
        }
    }

    // Tornando público para o ResolutionCalculator usar
    fun runCommandWithOutputPublic(command: String): String? {
        return runCommandWithOutput(command)
    }

    private fun runCommandWithOutput(command: String): String? {
        var process: Process? = null
        var os: DataOutputStream? = null
        var input: BufferedReader? = null
        var errorStream: BufferedReader? = null
        return try {
            process = Runtime.getRuntime().exec("su")
            os = DataOutputStream(process.outputStream)
            input = BufferedReader(InputStreamReader(process.inputStream))
            errorStream = BufferedReader(InputStreamReader(process.errorStream))

            os.writeBytes("$command\n")
            os.writeBytes("exit\n")
            os.flush()

            val output = StringBuilder()
            var line: String?
            while (input.readLine().also { line = it } != null) {
                output.append(line).append("\n")
            }

            val exitCode = process.waitFor()

            if (exitCode != 0) {
                val errorOutput = StringBuilder()
                while (errorStream.readLine().also { line = it } != null) {
                    errorOutput.append(line).append("\n")
                }
                Log.e(TAG, "runCommandWithOutput FAILED: $command -> exitCode=$exitCode, error=${errorOutput.toString().trim()}")
            }

            output.toString().trim()
        } catch (e: Exception) {
            Log.e(TAG, "runCommandWithOutput exception", e)
            null
        } finally {
            try { os?.close() } catch (_: Exception) {}
            try { input?.close() } catch (_: Exception) {}
            try { errorStream?.close() } catch (_: Exception) {}
            try { process?.destroy() } catch (_: Exception) {}
        }
    }

    fun toggleScreen(context: Context): Boolean {
        val backlightPath = findBacklightPath()
        if (backlightPath != null) {
            val brightnessFile = "$backlightPath/brightness"
            val currentBrightnessStr = runCommandWithOutput("cat $brightnessFile")
            if (currentBrightnessStr != null && currentBrightnessStr.isNotEmpty()) {
                val currentBrightness = currentBrightnessStr.toIntOrNull()
                if (currentBrightness != null) {
                    return if (currentBrightness > 0) {
                        saveLastBrightness(context, currentBrightness)
                        runCommand("echo 0 > $brightnessFile")
                    } else {
                        val last = getLastBrightness(context)
                        runCommand("echo $last > $brightnessFile")
                    }
                }
            }

            val blPowerFile = "$backlightPath/bl_power"
            val currentBlPowerStr = runCommandWithOutput("cat $blPowerFile")
            if (currentBlPowerStr != null && currentBlPowerStr.isNotEmpty()) {
                val current = currentBlPowerStr.toIntOrNull() ?: 0
                val newValue = if (current == 0) 1 else 0
                return runCommand("echo $newValue > $blPowerFile")
            }
        }
        return runCommand("input keyevent 26")
    }

    private fun findBacklightPath(): String? {
        val output = runCommandWithOutput("ls -d /sys/class/backlight/* 2>/dev/null | head -1")
        return output?.takeIf { it.isNotEmpty() }
    }

    private fun getLastBrightness(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_LAST_BRIGHTNESS, 255)
    }

    private fun saveLastBrightness(context: Context, value: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_LAST_BRIGHTNESS, value)
            .apply()
    }

    fun isScreenOn(context: Context): Boolean? {
        val backlightPath = findBacklightPath()
        if (backlightPath != null) {
            val brightness = runCommandWithOutput("cat $backlightPath/brightness")
            if (brightness != null) {
                val value = brightness.toIntOrNull()
                if (value != null) return value > 0
            }
            val blPower = runCommandWithOutput("cat $backlightPath/bl_power")
            if (blPower != null) {
                val value = blPower.toIntOrNull()
                if (value != null) return value == 0
            }
        }
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isInteractive
    }

    private fun findHallInputSysfs(): String? {
        val basePath = "/sys/devices/platform/soc/soc:xiaomi_hall/input"
        val output = runCommandWithOutput("ls -d $basePath/input* 2>/dev/null | head -1")
        return output?.takeIf { it.isNotEmpty() }
    }

    private fun getHallInhibitedPath(): String? {
        val inputDir = findHallInputSysfs() ?: return null
        return "$inputDir/inhibited"
    }

    fun disableHallSensor(): Boolean {
        val path = getHallInhibitedPath() ?: return false
        return runCommand("echo 1 > $path")
    }

    fun enableHallSensor(): Boolean {
        val path = getHallInhibitedPath() ?: return false
        return runCommand("echo 0 > $path")
    }

    fun isHallSensorDisabled(): Boolean {
        val path = getHallInhibitedPath() ?: return false
        val value = runCommandWithOutput("cat $path")?.trim()
        return value == "1"
    }
}