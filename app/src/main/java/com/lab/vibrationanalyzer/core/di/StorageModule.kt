package com.lab.vibrationanalyzer.core.di

import android.content.Context
import android.database.sqlite.SQLiteFullException
import com.lab.vibrationanalyzer.core.logging.AppLog
import com.lab.vibrationanalyzer.data.local.dao.SensorRecordDao
import com.lab.vibrationanalyzer.data.local.dao.SmartRuleDao
import com.lab.vibrationanalyzer.data.local.dao.StateEventDao
import com.lab.vibrationanalyzer.data.local.db.AppDatabase
import com.lab.vibrationanalyzer.data.local.prefs.SharedPrefsSettingsStorage
import com.lab.vibrationanalyzer.data.repository.SensorRecordRepositoryImpl
import com.lab.vibrationanalyzer.data.repository.SmartRuleRepositoryImpl
import com.lab.vibrationanalyzer.data.repository.StateEventRepositoryImpl
import com.lab.vibrationanalyzer.data.repository.ThresholdsRepositoryImpl
import com.lab.vibrationanalyzer.domain.repository.SensorRecordRepository
import com.lab.vibrationanalyzer.domain.repository.SettingsStorage
import com.lab.vibrationanalyzer.domain.repository.SmartRuleRepository
import com.lab.vibrationanalyzer.domain.repository.StateEventRepository
import com.lab.vibrationanalyzer.domain.repository.ThresholdsRepository
import com.lab.vibrationanalyzer.domain.settings.SystemSettings
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher

/** Локальне сховище: Room (ЛР5/ЛР7), SharedPreferences, репозиторії поверх них. */
@Module
@InstallIn(SingletonComponent::class)
object StorageModule {

    private const val EMERGENCY_SENSOR_ROWS = 5_000

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase = AppDatabase.getInstance(context)

    @Provides
    fun provideSensorRecordDao(db: AppDatabase): SensorRecordDao = db.sensorRecordDao()

    @Provides
    fun provideStateEventDao(db: AppDatabase): StateEventDao = db.stateEventDao()

    @Provides
    fun provideSmartRuleDao(db: AppDatabase): SmartRuleDao = db.smartRuleDao()

    @Provides
    @Singleton
    fun provideSettingsStorage(@ApplicationContext context: Context): SettingsStorage =
        SharedPrefsSettingsStorage(context)

    @Provides
    @Singleton
    fun provideSystemSettings(storage: SettingsStorage): SystemSettings = SystemSettings(storage)

    @Provides
    @Singleton
    fun provideThresholdsRepository(storage: SettingsStorage): ThresholdsRepository =
        ThresholdsRepositoryImpl(storage)

    @Provides
    @Singleton
    fun provideSensorRecordRepository(
        dao: SensorRecordDao,
        @IoDispatcher io: CoroutineDispatcher
    ): SensorRecordRepository = SensorRecordRepositoryImpl(dao, io)

    @Provides
    @Singleton
    fun provideStateEventRepository(
        dao: StateEventDao,
        sensorRecords: SensorRecordRepository,
        @IoDispatcher io: CoroutineDispatcher
    ): StateEventRepository = StateEventRepositoryImpl(
        dao = dao,
        ioDispatcher = io,
        isDiskFull = { it is SQLiteFullException || it.message?.contains("SQLITE_FULL") == true },
        extraCleanup = { sensorRecords.deleteOldest(EMERGENCY_SENSOR_ROWS) },
        logcat = { AppLog.w("STORAGE", it) }
    )

    @Provides
    @Singleton
    fun provideSmartRuleRepository(
        dao: SmartRuleDao,
        @IoDispatcher io: CoroutineDispatcher
    ): SmartRuleRepository = SmartRuleRepositoryImpl(dao, io)
}
