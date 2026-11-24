package com.lab.vibrationanalyzer.core.logging

import com.lab.vibrationanalyzer.testutil.RecordingLogger
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class AppLogTest {

    @After
    fun tearDown() = AppLog.install(NoOpLogger)

    @Test
    fun forwardsAllLevelsToInstalledLogger() {
        val logger = RecordingLogger()
        AppLog.install(logger)
        val t = RuntimeException("x")
        AppLog.d("T", "d")
        AppLog.i("T", "i")
        AppLog.w("T", "w", t)
        AppLog.e("T", "e", t)
        assertEquals(listOf('D', 'I', 'W', 'E'), logger.entries.map { it.level })
        assertEquals(t, logger.entries.last().throwable)
    }

    @Test
    fun noOpLoggerIgnoresEverything() {
        AppLog.install(NoOpLogger)
        AppLog.d("T", "d")
        AppLog.i("T", "i")
        AppLog.w("T", "w")
        AppLog.e("T", "e", RuntimeException())
        assertEquals(NoOpLogger, AppLog.logger)
    }
}
