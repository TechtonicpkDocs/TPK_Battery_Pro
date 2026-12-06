package pk.techtonic.phonefree

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader

object ShizukuRunner {

    fun isBinderAlive(): Boolean {
        return try {
            Shizuku.pingBinder()
        } catch (e: Exception) {
            false
        }
    }

    fun hasPermission(): Boolean {
        return try {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (e: Exception) {
            false
        }
    }

    fun requestPermission(requestCode: Int) {
        try {
            Shizuku.requestPermission(requestCode)
        } catch (e: Exception) {
            // binder not ready; caller shows guidance
        }
    }

    /** Runs a shell script through Shizuku and returns stdout + stderr. */
    fun runShell(script: String): ShellResult {
        return try {
            val process = Shizuku.newProcess(arrayOf("sh", "-c", script), null, null)
            val out = readAll(process.inputStream)
            val err = readAll(process.errorStream)
            val code = process.waitFor()
            ShellResult(code, out, err)
        } catch (e: Exception) {
            ShellResult(-1, "", e.message ?: "Shizuku error")
        }
    }

    private fun readAll(stream: java.io.InputStream): String {
        val sb = StringBuilder()
        try {
            val reader = BufferedReader(InputStreamReader(stream))
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                sb.append(line).append('\n')
            }
        } catch (e: Exception) {
            // ignore read errors
        }
        return sb.toString()
    }

    data class ShellResult(val code: Int, val stdout: String, val stderr: String)
}
