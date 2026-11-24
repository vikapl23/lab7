package com.lab.vibrationanalyzer.core.di

import com.lab.vibrationanalyzer.core.logging.AppLogger
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CoroutinesModule {

    /**
     * Область корутин рівня додатка. SupervisorJob — падіння однієї корутини не зупиняє решту;
     * необроблений виняток пишеться в Logcat повністю (зі stacktrace), додаток не падає.
     */
    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(logger: AppLogger): CoroutineScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main.immediate +
            CoroutineExceptionHandler { _, e -> logger.e("APP_SCOPE", "необроблений виняток у applicationScope", e) }
    )

    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO
}
