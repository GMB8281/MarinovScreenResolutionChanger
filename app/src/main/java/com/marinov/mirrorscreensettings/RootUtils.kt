package com.marinov.mirrorscreensettings

import java.io.DataOutputStream

object RootUtils {

    // Verifica se o root está acessível
    fun isRootAvailable(): Boolean {
        return runCommand("echo root_check")
    }

    // Executa comando via 'su'
    fun runCommand(command: String): Boolean {
        var process: Process? = null
        var os: DataOutputStream? = null
        try {
            process = Runtime.getRuntime().exec("su")
            os = DataOutputStream(process.outputStream)
            os.writeBytes("$command\n")
            os.writeBytes("exit\n")
            os.flush()

            val exitValue = process.waitFor()
            return exitValue == 0
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        } finally {
            try {
                os?.close()
                process?.destroy()
            } catch (e: Exception) {
                // Ignorar erro no fechamento
            }
        }
    }
}