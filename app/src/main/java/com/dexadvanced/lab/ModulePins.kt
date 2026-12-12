package com.dexadvanced.lab

import android.content.Context

/**
 * Local, install-independent navigation pin state.
 *
 * Only pinned modules appear in the host navigation bar. The first run after upgrading
 * initializes the pin set with the modules that are already installed so existing users
 * keep their current menu.
 */
internal object ModulePins {
    private const val PREFS = "lab"
    private const val KEY_PINNED = "pinned_modules"
    private const val KEY_INITIALIZED = "pinned_initialized"

    fun pinned(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_PINNED, emptySet())
            ?.toSet()
            ?: emptySet()

    fun ensureInitialized(context: Context, installedIds: Collection<String>) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_INITIALIZED, false)) return
        prefs.edit()
            .putStringSet(KEY_PINNED, installedIds.toSet())
            .putBoolean(KEY_INITIALIZED, true)
            .apply()
    }

    fun pin(context: Context, id: String) {
        update(context) { it + id }
    }

    fun toggle(context: Context, id: String) {
        update(context) { if (it.contains(id)) it - id else it + id }
    }

    private fun update(context: Context, transform: (Set<String>) -> Set<String>) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().putStringSet(KEY_PINNED, transform(pinned(context))).apply()
    }
}
