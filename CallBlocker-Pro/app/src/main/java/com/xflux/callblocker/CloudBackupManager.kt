package com.xflux.callblocker

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.work.BackoffPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Mantém um arquivo JSON no provedor escolhido pelo usuário (Drive, OneDrive
 * ou outro provedor SAF). A permissão persistente permite sincronizar depois
 * que a tela fecha ou o processo do app é recriado.
 */
object CloudBackupManager {
    private const val PREFS = "cloud_backup_settings"
    private const val KEY_URI = "backup_uri"
    private const val UNIQUE_WORK = "callblocker-cloud-backup"
    private val mutex = Mutex()

    fun isConnected(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_URI, null) != null

    fun connect(context: Context, uri: Uri, grantFlags: Int) {
        val requiredFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
            Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        val flags = grantFlags and requiredFlags
        require((flags and requiredFlags) == requiredFlags) {
            "O provedor não concedeu permissão de leitura e gravação para manter o backup automático."
        }
        try {
            context.contentResolver.takePersistableUriPermission(uri, flags)
        } catch (error: Exception) {
            throw IllegalStateException(
                "Este provedor não permite acesso persistente ao arquivo. Escolha Google Drive, OneDrive ou outro provedor compatível.",
                error
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_URI, uri.toString()).apply()
    }

    /** Agenda uma cópia durável; o trabalho continua mesmo se a tela for fechada. */
    fun requestSync(context: Context) {
        val request = OneTimeWorkRequestBuilder<CloudBackupWorker>()
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            UNIQUE_WORK,
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            request
        )
    }

    suspend fun sync(context: Context): Int? = mutex.withLock {
        val uriText = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_URI, null) ?: return@withLock null
        val uri = Uri.parse(uriText)
        val output = runCatching {
            context.contentResolver.openOutputStream(uri, "wt")
        }.getOrNull() ?: context.contentResolver.openOutputStream(uri, "w")
            ?: error("Não foi possível gravar no arquivo conectado.")
        output.use { BackupManager.export(context, it) }
    }

    suspend fun restoreAndConnect(
        context: Context,
        uri: Uri,
        grantFlags: Int
    ): CloudRestoreResult {
        // Restaurar só exige leitura. Alguns provedores não concedem escrita ao
        // selecionar um arquivo existente; nesse caso a restauração ainda funciona.
        val input = context.contentResolver.openInputStream(uri)
            ?: error("Não foi possível abrir o backup no provedor escolhido.")
        val inserted = input.use { BackupManager.restore(context, it) }

        val connected = runCatching {
            connect(context, uri, grantFlags)
            sync(context)
        }.isSuccess
        return CloudRestoreResult(inserted, connected)
    }
}


data class CloudRestoreResult(val importedRows: Int, val connectedForSync: Boolean)
