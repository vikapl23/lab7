package com.lab.vibrationanalyzer.core.di

import com.lab.vibrationanalyzer.core.logging.AppLogger
import com.lab.vibrationanalyzer.core.logging.LogcatLogger
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** DEBUG-збірка: усі логи (і помилки зі stacktrace) йдуть у Logcat. Файл лежить у src/debug. */
@Module
@InstallIn(SingletonComponent::class)
object LoggingModule {
    @Provides
    @Singleton
    fun provideLogger(): AppLogger = LogcatLogger()
}
