package com.xflux.callblocker

import android.content.Context
import android.content.pm.PackageManager
import android.telephony.PhoneNumberUtils
import android.net.Uri
import android.provider.ContactsContract

object AllowList {
    private const val PREF = "allow_list"
    fun manual(context: Context): Set<String> = context.getSharedPreferences(PREF, 0)
        .getStringSet("numbers", emptySet())?.toSet() ?: emptySet()
    fun add(context: Context, number: String) {
        val clean = normalize(number)
        if (clean.isBlank()) return
        context.getSharedPreferences(PREF, 0).edit()
            .putStringSet("numbers", (manual(context) + clean).toMutableSet()).apply()
        CloudBackupManager.requestSync(context)
    }
    fun remove(context: Context, number: String) {
        context.getSharedPreferences(PREF, 0).edit()
            .putStringSet("numbers", (manual(context) - normalize(number)).toMutableSet()).apply()
        CloudBackupManager.requestSync(context)
    }
    fun isAllowed(context: Context, raw: String): Boolean {
        if (raw.isBlank()) return false
        if (manual(context).any { PhoneNumberUtils.compare(it, raw) }) return true
        if (context.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return false
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(raw))
        return try {
            context.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup._ID), null, null, null)
                ?.use { it.moveToFirst() } ?: false
        } catch (_: SecurityException) { false } catch (_: Exception) { false }
    }
    fun normalize(value: String): String = value.filter { it.isDigit() }.let {
        if (it.startsWith("00")) it.drop(2) else it
    }
}

/** Lista manual de bloqueio. Tem prioridade sobre contatos e números permitidos. */
object BlockList {
    private const val PREF = "manual_block_list"
    fun all(context: Context): Set<String> = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        .getStringSet("numbers", emptySet())?.toSet() ?: emptySet()
    fun add(context: Context, number: String) {
        val clean = AllowList.normalize(number)
        if (clean.isBlank()) return
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putStringSet("numbers", (all(context) + clean).toMutableSet()).apply()
        CloudBackupManager.requestSync(context)
    }
    fun remove(context: Context, number: String) {
        val clean = AllowList.normalize(number)
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putStringSet("numbers", (all(context) - clean).toMutableSet()).apply()
        CloudBackupManager.requestSync(context)
    }
    fun contains(context: Context, raw: String): Boolean =
        raw.isNotBlank() && all(context).any { android.telephony.PhoneNumberUtils.compare(it, raw) }
}
