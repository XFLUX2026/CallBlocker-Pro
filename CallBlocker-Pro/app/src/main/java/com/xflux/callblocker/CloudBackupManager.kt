package com.xflux.callblocker

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Mantém um único arquivo JSON no provedor escolhido pelo usuário (Google Drive,
 * OneDrive ou outro provedor SAF). O URI persistido permite atualizar o mesmo
 * arquivo automaticamente enquanto a permissão do provedor continuar válida.
 */
object CloudBackupManager {
    private const val PREFS = "cloud_backup_settings"
    private const val KEY_URI = "backup_uri"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    fun isConnected(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_URI, null) != null

    fun connect(context: Context, uri: Uri, grantFlags: Int) {
        val flags = grantFlags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or
            Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        try {
            context.contentResolver.takePersistableUriPermission(uri, flags)
        } catch (_: SecurityException) {
            // Alguns provedores não oferecem permissão persistente. O backup manual
            // ainda funciona durante a sessão, mas a sincronização futura pode falhar.
        } catch (_: UnsupportedOperationException) {
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_URI, uri.toString()).apply()
    }

    fun requestSync(context: Context) {
        val appContext = context.applicationContext
        scope.launch { runCatching { sync(appContext) } }
    }

    suspend fun sync(context: Context): Int? = mutex.withLock {
        val uriText = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_URI, null) ?: return@withLock null
        val uri = Uri.parse(uriText)
        val output = context.contentResolver.openOutputStream(uri, "wt")
            ?: context.contentResolver.openOutputStream(uri)
            ?: error("Não foi possível gravar no arquivo conectado.")
        output.use { BackupManager.export(context, it) }
    }

    suspend fun restoreAndConnect(
        context: Context,
        uri: Uri,
        grantFlags: Int
    ): Int {
        connect(context, uri, grantFlags)
        val input = context.contentResolver.openInputStream(uri)
            ?: error("Não foi possível abrir o backup no provedor escolhido.")
        val inserted = input.use { BackupManager.restore(context, it) }
        // Atualiza o arquivo na nuvem com a mesclagem final, sem perder dados locais.
        sync(context)
        return inserted
    }
}
