package com.lab.vibrationanalyzer

import android.app.Application
import com.lab.vibrationanalyzer.core.di.AppContainer

/**
 * Клас Application живе весь час, поки живе процес додатка.
 *
 * ЛР7: уся «збірка» системи винесена в [AppContainer] (Manual DI). Тут лише створюємо
 * контейнер і запускаємо фонові частини: оркестратор, синхронізацію з хмарою, сторож пам'яті.
 */
class SmartVibrationApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.start()
    }
}
