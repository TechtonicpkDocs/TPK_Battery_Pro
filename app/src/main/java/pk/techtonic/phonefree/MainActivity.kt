package pk.techtonic.phonefree

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import rikka.shizuku.Shizuku

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var statusText: TextView
    private lateinit var lastFreezeText: TextView
    private lateinit var allowCountText: TextView
    private lateinit var adapter: AppListAdapter
    private val appEntries = mutableListOf<AppEntry>()

    private val shizukuPermissionListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == REQ_SHIZUKU) {
                refreshStatus()
                if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(this, "Shizuku ki ijazat mil gayi", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Shizuku ki ijazat nahi mili", Toast.LENGTH_LONG).show()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = Prefs(this)

        statusText = findViewById(R.id.status_text)
        lastFreezeText = findViewById(R.id.last_freeze_text)
        allowCountText = findViewById(R.id.allow_count_text)

        val shizukuButton: Button = findViewById(R.id.shizuku_button)
        shizukuButton.setOnClickListener { ensureShizuku() }

        val freezeButton: Button = findViewById(R.id.freeze_now_button)
        freezeButton.setOnClickListener { askFreezeNow() }

        val autoSwitch: Switch = findViewById(R.id.auto_freeze_switch)
        autoSwitch.isChecked = prefs.autoFreeze
        autoSwitch.setOnCheckedChangeListener { _, checked ->
            prefs.autoFreeze = checked
            if (checked) {
                FreezeGuardService.start(this)
            } else {
                stopService(Intent(this, FreezeGuardService::class.java))
            }
        }

        val recycler: RecyclerView = findViewById(R.id.apps_recycler)
        recycler.layoutManager = LinearLayoutManager(this)
        adapter = AppListAdapter(appEntries) { entry ->
            val allowlist = prefs.getAllowlist()
            if (entry.checked) {
                if (allowlist.size >= 2 && entry.packageName !in allowlist) {
                    Toast.makeText(this, "Sirf 2 apps chalne ki ijazat hai", Toast.LENGTH_SHORT).show()
                    false
                } else {
                    allowlist.add(entry.packageName)
                    prefs.setAllowlist(allowlist)
                    updateAllowCount()
                    true
                }
            } else {
                allowlist.remove(entry.packageName)
                prefs.setAllowlist(allowlist)
                updateAllowCount()
                true
            }
        }
        recycler.adapter = adapter

        Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)
        askNotificationPermission()
        loadApps()
        refreshStatus()
        if (prefs.autoFreeze) {
            FreezeGuardService.start(this)
        }
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
        lastFreezeText.text = prefs.lastFreezeText
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTIF)
            }
        }
    }

    private fun loadApps() {
        val allowlist = prefs.getAllowlist()
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = packageManager.queryIntentActivities(launcherIntent, 0)
        val seen = mutableSetOf<String>()
        val list = mutableListOf<AppEntry>()
        for (info in resolveInfos) {
            val pkg = info.activityInfo.packageName
            if (pkg == packageName) continue
            if (pkg in FreezeEngine.PROTECTED) continue
            if (!seen.add(pkg)) continue
            val label = info.loadLabel(packageManager).toString()
            list.add(AppEntry(pkg, label, pkg in allowlist))
        }
        list.sortBy { it.label.lowercase() }
        appEntries.clear()
        appEntries.addAll(list)
        adapter.notifyDataSetChanged()
        updateAllowCount()
    }

    private fun updateAllowCount() {
        val n = prefs.getAllowlist().size
        allowCountText.text = "Chalne ki ijazat: " + n + " / 2 apps"
    }

    private fun ensureShizuku() {
        if (!ShizukuRunner.isBinderAlive()) {
            AlertDialog.Builder(this)
                .setTitle("Shizuku nahi chal raha")
                .setMessage("Pehle Shizuku app khol kar Start karein (Wireless debugging ON hona chahiye), phir dobara koshish karein.")
                .setPositiveButton("Theek hai", null)
                .show()
            return
        }
        if (!ShizukuRunner.hasPermission()) {
            ShizukuRunner.requestPermission(REQ_SHIZUKU)
        } else {
            Toast.makeText(this, "Shizuku tayyar hai", Toast.LENGTH_SHORT).show()
        }
    }

    private fun refreshStatus() {
        val alive = ShizukuRunner.isBinderAlive()
        val granted = ShizukuRunner.hasPermission()
        statusText.text = when {
            !alive -> "Shizuku: BAND hai — pehle Shizuku Start karein"
            !granted -> "Shizuku: chal raha hai — ijazat dein"
            else -> "Shizuku: TAYYAR hai"
        }
    }

    private fun askFreezeNow() {
        if (!ShizukuRunner.isBinderAlive() || !ShizukuRunner.hasPermission()) {
            ensureShizuku()
            return
        }
        val allowlist = prefs.getAllowlist()
        Thread {
            val listResult = ShizukuRunner.runShell("pm list packages -3")
            val targets = listResult.stdout.lines()
                .map { it.removePrefix("package:").trim() }
                .filter { it.isNotEmpty() }
                .filter { it !in allowlist }
                .filter { it !in FreezeEngine.PROTECTED }
            runOnUiThread {
                val message = "Kya aap in " + targets.size + " apps ko force stop karna chahte hain?\n\n" +
                    "Chalne ki ijazat: " + allowlist.size + " app(s)\n" +
                    "Clock kabhi band nahi hogi."
                AlertDialog.Builder(this)
                    .setTitle("Do you want to force stop?")
                    .setMessage(message)
                    .setPositiveButton("Haan, band karo") { _, _ -> doFreezeNow() }
                    .setNegativeButton("Nahi", null)
                    .show()
            }
        }.start()
    }

    private fun doFreezeNow() {
        Thread {
            val result = FreezeEngine.runFreezePass(this, prefs.getAllowlist())
            val text = if (!result.shizukuOk) {
                "Freeze nahi hua: " + result.error
            } else {
                "Aakhri freeze: " + result.attempted + " apps band"
            }
            prefs.lastFreezeText = text
            runOnUiThread {
                lastFreezeText.text = text
                Toast.makeText(this, text, Toast.LENGTH_LONG).show()
            }
        }.start()
    }

    companion object {
        const val REQ_SHIZUKU = 100
        const val REQ_NOTIF = 101
    }
}
