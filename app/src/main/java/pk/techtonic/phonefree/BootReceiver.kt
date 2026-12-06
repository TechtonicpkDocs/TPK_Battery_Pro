package pk.techtonic.phonefree

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Intent.ACTION_BOOT_COMPLETED == intent.action) {
            val prefs = Prefs(context)
            if (prefs.autoFreeze) {
                FreezeGuardService.start(context)
            }
        }
    }
}
