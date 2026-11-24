package com.lab.vibrationanalyzer.core.di

import android.content.Context
import com.lab.vibrationanalyzer.data.device.actuator.SmartActuator
import com.lab.vibrationanalyzer.data.device.ble.MockBleConnector
import com.lab.vibrationanalyzer.data.device.ble.MockBleScanner
import com.lab.vibrationanalyzer.data.device.ml.ActivityClassifier
import com.lab.vibrationanalyzer.data.device.sensor.SensorReader
import com.lab.vibrationanalyzer.data.device.system.StorageMonitor
import com.lab.vibrationanalyzer.domain.device.ISensorReader
import com.lab.vibrationanalyzer.domain.device.ISmartActuator
import com.lab.vibrationanalyzer.domain.device.IStorageMonitor
import com.lab.vibrationanalyzer.domain.device.VibrationClassifierFactory
import com.lab.vibrationanalyzer.domain.device.ble.IBleConnector
import com.lab.vibrationanalyzer.domain.device.ble.IBleScanner
import com.lab.vibrationanalyzer.domain.engine.MedianNoiseFilter
import com.lab.vibrationanalyzer.domain.engine.NoiseFilter
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope

/** Обгортки над «залізом»: сенсор (ЛР1), Mock-BLE (ЛР2), актуатори (ЛР4), ШІ (ЛР6), пам'ять (ЛР7). */
@Module
@InstallIn(SingletonComponent::class)
object DeviceModule {

    @Provides
    fun provideSensorReader(@ApplicationContext context: Context): ISensorReader = SensorReader(context)

    /** Один актуатор на процес: ним керують і екран «Керування», і кнопки Dashboard. */
    @Provides
    @Singleton
    fun provideActuator(@ApplicationContext context: Context): ISmartActuator = SmartActuator(context)

    @Provides
    @Singleton
    fun provideBleScanner(): IBleScanner = MockBleScanner()

    /** Спільне BLE-з'єднання з VibroHub-15 (живе в applicationScope, а не у viewModelScope). */
    @Provides
    @Singleton
    fun provideBleConnector(@ApplicationScope scope: CoroutineScope): IBleConnector = MockBleConnector(scope = scope)

    @Provides
    @Singleton
    fun provideStorageMonitor(@ApplicationContext context: Context): IStorageMonitor = StorageMonitor(context)

    @Provides
    fun provideClassifierFactory(@ApplicationContext context: Context): VibrationClassifierFactory =
        VibrationClassifierFactory { ActivityClassifier(context) }

    /** Новий фільтр на кожен запит: у фільтра є внутрішній буфер, ділити його не можна. */
    @Provides
    fun provideNoiseFilter(): NoiseFilter = MedianNoiseFilter()
}
