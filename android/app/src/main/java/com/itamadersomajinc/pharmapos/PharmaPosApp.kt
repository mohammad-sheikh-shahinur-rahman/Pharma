package com.itamadersomajinc.pharmapos

import android.app.Application
import com.itamadersomajinc.pharmapos.data.backup.AutoBackupWorker
import com.itamadersomajinc.pharmapos.data.migration.LegacyDataMigrator
import com.itamadersomajinc.pharmapos.domain.repository.PharmaRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class PharmaPosApp : Application() {

    @Inject
    lateinit var repository: PharmaRepository

    @Inject
    lateinit var legacyMigrator: LegacyDataMigrator

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            runCatching {
                legacyMigrator.migrateIfNeeded()
                repository.ensureSeeded()
            }
        }
        AutoBackupWorker.schedule(this)
    }
}
