package com.lab.vibrationanalyzer.data.repository

import com.lab.vibrationanalyzer.data.local.prefs.InMemorySettingsStorage
import com.lab.vibrationanalyzer.domain.model.AlarmThresholds
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThresholdsRepositoryImplTest {

    @Test
    fun startsWithDefaultsWhenStorageEmpty() {
        val repo = ThresholdsRepositoryImpl(InMemorySettingsStorage())
        assertEquals(AlarmThresholds.DEFAULT, repo.thresholds.value)
    }

    @Test
    fun savedValuesSurviveRestart() = runTest {
        val storage = InMemorySettingsStorage()
        val custom = AlarmThresholds(warningRms = 0.6f, criticalRms = 2.4f, hysteresisPercent = 30, confirmDelayMs = 800, alarmRepeatSec = 10)
        ThresholdsRepositoryImpl(storage).save(custom)
        assertEquals(custom, ThresholdsRepositoryImpl(storage).thresholds.value)   // «новий запуск»
        assertTrue(storage.contains("threshold_critical_rms"))
    }

    @Test
    fun corruptedStorageFallsBackToDefaults() {
        val storage = InMemorySettingsStorage().apply {
            putFloat("threshold_warning_rms", 3f)
            putFloat("threshold_critical_rms", 1f)   // критичний нижче «уваги» — логіка зламалась би
        }
        assertEquals(AlarmThresholds.DEFAULT, ThresholdsRepositoryImpl(storage).thresholds.value)
    }

    @Test(expected = IllegalArgumentException::class)
    fun refusesToSaveInvalidThresholds() = runTest {
        ThresholdsRepositoryImpl(InMemorySettingsStorage()).save(AlarmThresholds(hysteresisPercent = 99))
    }

    @Test
    fun resetWritesDefaults() = runTest {
        val repo = ThresholdsRepositoryImpl(InMemorySettingsStorage())
        repo.save(AlarmThresholds(criticalRms = 3f))
        repo.reset()
        assertEquals(AlarmThresholds.DEFAULT, repo.thresholds.value)
    }
}
