package com.xflux.callblocker

import android.content.Context

/** DDDs liberados: qualquer número brasileiro com um destes códigos pode ligar. */
object DddAllowList {
    private const val PREFS = "allowed_ddd_settings"
    private const val KEY_CODES = "codes"

    fun all(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_CODES, emptySet())?.toSet() ?: emptySet()

    fun add(context: Context, ddd: String) {
        val clean = ddd.filter { it.isDigit() }.take(2)
        if (clean.length != 2) return
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putStringSet(KEY_CODES, (all(context) + clean).toMutableSet()).apply()
        CloudBackupManager.requestSync(context)
    }

    fun remove(context: Context, ddd: String) {
        val clean = ddd.filter { it.isDigit() }.take(2)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putStringSet(KEY_CODES, (all(context) - clean).toMutableSet()).apply()
        CloudBackupManager.requestSync(context)
    }

    fun isAllowed(context: Context, raw: String): Boolean {
        val digits = raw.filter { it.isDigit() }
        val ddd = when {
            digits.length >= 12 && digits.startsWith("55") -> digits.substring(2, 4)
            digits.length == 11 || digits.length == 10 -> digits.substring(0, 2)
            else -> return false
        }
        return ddd in all(context)
    }
}
