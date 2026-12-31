package com.itamadersomajinc.pharmapos.data.backup

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.itamadersomajinc.pharmapos.data.repository.PharmaRepositoryImpl
import com.itamadersomajinc.pharmapos.di.BackupEntryPoint
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/** Daily local backup worker. Runs only when the configured frequency is DAILY. */
class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(applicationContext, BackupEntryPoint::class.java)
        val repository = entryPoint.repository()
        val backupManager = entryPoint.backupManager()
        val config = repository.backupConfig().first()
        if (config.auto_backup_frequency != "DAILY") return Result.success()
        return try {
            backupManager.createLocalSnapshot(alsoSaveToDownloads = false)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_NAME = "pharmapos_daily_backup"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(24, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
