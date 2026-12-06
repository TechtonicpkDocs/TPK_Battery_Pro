package pk.techtonic.phonefree

import android.content.Context

object FreezeEngine {

    /** Packages that are NEVER frozen, no matter what. Clock is in here. */
    val PROTECTED: Set<String> = setOf(
        "pk.techtonic.phonefree",
        "moe.shizuku.privileged.api",
        "android",
        "com.android.systemui",
        "com.android.phone",
        "com.android.server.telecom",
        "com.google.android.dialer",
        "com.android.settings",
        // Clock apps — alarm must keep working
        "com.android.deskclock",
        "com.google.android.deskclock",
        "com.android.alarmclock",
        "com.vivo.alarmclock",
        "com.sec.android.app.clock"
    )

    data class FreezeResult(
        val attempted: Int,
        val failed: List<String>,
        val shizukuOk: Boolean,
        val error: String
    )

    /** Freeze every third-party package except the allowlist and PROTECTED. */
    fun runFreezePass(context: Context, allowlist: Set<String>): FreezeResult {
        if (!ShizukuRunner.isBinderAlive()) {
            return FreezeResult(0, emptyList(), false, "Shizuku nahi chal raha")
        }
        if (!ShizukuRunner.hasPermission()) {
            return FreezeResult(0, emptyList(), false, "Shizuku ki ijazat nahi mili")
        }
        val listResult = ShizukuRunner.runShell("pm list packages -3")
        if (listResult.code != 0) {
            return FreezeResult(0, emptyList(), true, "Package list nahi mili")
        }
        val targets = listResult.stdout.lines()
            .map { it.removePrefix("package:").trim() }
            .filter { it.isNotEmpty() }
            .filter { it !in allowlist }
            .filter { it !in PROTECTED }
        if (targets.isEmpty()) {
            return FreezeResult(0, emptyList(), true, "")
        }
        val script = StringBuilder()
        for (pkg in targets) {
            script.append("am force-stop ").append(pkg).append("; ")
        }
        script.append("echo FREEZE_DONE")
        val result = ShizukuRunner.runShell(script.toString())
        val failed = mutableListOf<String>()
        for (line in result.stderr.lines()) {
            if (line.contains("Error", ignoreCase = true)) {
                failed.add(line)
            }
        }
        return FreezeResult(targets.size, failed, true, "")
    }
}
