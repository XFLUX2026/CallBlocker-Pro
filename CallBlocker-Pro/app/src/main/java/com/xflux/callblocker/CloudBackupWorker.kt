package com.xflux.callblocker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class CloudBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result = try {
        CloudBackupManager.sync(applicationContext)
        Result.success()
    } catch (_: SecurityException) {
        // A permissão do provedor foi revogada; o usuário precisa reconectar o arquivo.
        Result.failure()
    } catch (_: IllegalArgumentException) {
        Result.failure()
    } catch (_: Exception) {
        Result.retry()
    }
}
