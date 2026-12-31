package com.itamadersomajinc.pharmapos.di

import android.content.Context
import androidx.room.Room
import com.itamadersomajinc.pharmapos.data.backup.BackupManager
import com.itamadersomajinc.pharmapos.data.local.PharmaDao
import com.itamadersomajinc.pharmapos.data.local.PharmaPosDatabase
import com.itamadersomajinc.pharmapos.data.migration.LegacyDataMigrator
import com.itamadersomajinc.pharmapos.data.repository.PharmaRepositoryImpl
import com.itamadersomajinc.pharmapos.data.session.SessionStore
import com.itamadersomajinc.pharmapos.domain.engine.HybridLogicalClock
import com.itamadersomajinc.pharmapos.domain.repository.PharmaRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
        explicitNulls = false
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PharmaPosDatabase =
        Room.databaseBuilder(context, PharmaPosDatabase::class.java, PharmaPosDatabase.DB_NAME)
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    @Singleton
    fun provideDao(db: PharmaPosDatabase): PharmaDao = db.dao()

    @Provides
    @Singleton
    fun provideRepository(db: PharmaPosDatabase, dao: PharmaDao, json: Json): PharmaRepository =
        PharmaRepositoryImpl(db, dao, json)

    @Provides
    @Singleton
    fun provideSessionStore(@ApplicationContext context: Context, json: Json): SessionStore = SessionStore(context)

    @Provides
    @Singleton
    fun provideBackupManager(@ApplicationContext context: Context, repository: PharmaRepository): BackupManager =
        BackupManager(context, repository)

    @Provides
    @Singleton
    fun provideLegacyMigrator(
        @ApplicationContext context: Context,
        dao: PharmaDao,
        sessionStore: SessionStore
    ): LegacyDataMigrator = LegacyDataMigrator(context, dao, sessionStore)

    @Provides
    @Singleton
    fun provideHlcClock(): HybridLogicalClock = HybridLogicalClock("DESKTOP_MAIN")
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface BackupEntryPoint {
    fun repository(): PharmaRepository
    fun backupManager(): BackupManager
}
