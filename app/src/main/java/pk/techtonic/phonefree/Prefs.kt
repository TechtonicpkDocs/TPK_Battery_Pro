package pk.techtonic.phonefree

import android.content.Context
import android.content.SharedPreferences

class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.getSharedPreferences("phonefree", Context.MODE_PRIVATE)

    var autoFreeze: Boolean
        get() = sp.getBoolean("auto_freeze", true)
        set(v) = sp.edit().putBoolean("auto_freeze", v).apply()

    fun getAllowlist(): MutableSet<String> =
        sp.getStringSet("allowlist", emptySet())?.toMutableSet() ?: mutableSetOf()

    fun setAllowlist(set: Set<String>) {
        sp.edit().putStringSet("allowlist", set).apply()
    }

    var lastFreezeText: String
        get() = sp.getString("last_freeze", "—") ?: "—"
        set(v) = sp.edit().putString("last_freeze", v).apply()
}
