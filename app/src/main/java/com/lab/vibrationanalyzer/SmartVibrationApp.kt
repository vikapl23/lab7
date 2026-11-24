package com.lab.vibrationanalyzer

import android.app.Application
import com.lab.vibrationanalyzer.core.logging.AppLog
import com.lab.vibrationanalyzer.core.logging.AppLogger
import com.lab.vibrationanalyzer.core.startup.AppInitializer
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Клас Application живе весь час, поки живе процес додатка.
 *
 * ЛР7: залежності створює Hilt (@HiltAndroidApp генерує контейнер SingletonComponent).
 * Тут лише встановлюємо логер для поточного build type і запускаємо фонові частини системи.
 */
@HiltAndroidApp
class SmartVibrationApp : Application() {

    @Inject lateinit var logger: AppLogger
    @Inject lateinit var initializer: AppInitializer

    override fun onCreate() {
        super.onCreate()   // тут Hilt впроваджує поля @Inject
        AppLog.install(logger)
        initializer.start()
    }
}
