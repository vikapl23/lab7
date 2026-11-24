package com.lab.vibrationanalyzer.core.di

import com.lab.vibrationanalyzer.core.logging.AppLogger
import com.lab.vibrationanalyzer.core.logging.NoOpLogger
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * RELEASE-збірка: логів немає. Файл лежить у src/release, тож у debug-збірку він не потрапляє,
 * а LogcatLogger з release-APK/AAB вирізає R8 як невикористаний клас.
 */
@Module
@InstallIn(SingletonComponent::class)
object LoggingModule {
    @Provides
    @Singleton
    fun provideLogger(): AppLogger = NoOpLogger
}
