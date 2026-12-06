package pk.techtonic.phonefree

import android.content.pm.PackageManager
import android.os.Parcel
import moe.shizuku.server.IShizukuService
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuRemoteProcess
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

    /**
     * Runs a shell script through Shizuku and returns stdout + stderr.
     *
     * Shizuku API 13.x made Shizuku.newProcess private, so the process is
     * started on the service binder directly (aidl artifact, compile dep of
     * the api artifact) and wrapped with ShizukuRemoteProcess.CREATOR,
     * which re-reads the remote binder from a Parcel.
     */
    fun runShell(script: String): ShellResult {
        return try {
            val binder = Shizuku.getBinder()
                ?: return ShellResult(-1, "", "Shizuku binder nahi mila")
            val service = IShizukuService.Stub.asInterface(binder)
            val remote = service.newProcess(arrayOf("sh", "-c", script), null, null)
            val parcel = Parcel.obtain()
            parcel.writeStrongBinder(remote.asBinder())
            parcel.setDataPosition(0)
            val process = ShizukuRemoteProcess.CREATOR.createFromParcel(parcel)
            parcel.recycle()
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
