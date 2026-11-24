package com.lab.vibrationanalyzer.domain.engine

import kotlinx.coroutines.flow.update

import com.lab.vibrationanalyzer.domain.model.EventType
import com.lab.vibrationanalyzer.domain.model.SystemStatus

import com.lab.vibrationanalyzer.domain.model.VibrationClass
import com.lab.vibrationanalyzer.domain.model.VibrationState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** ЛР7. Коли подія потрапляє в журнал: debounce стану, клас ШІ, актуатор, «пульс». */
class SystemStateTrackerTest {

    private fun input(t: Long, state: VibrationState = VibrationState.NORMAL, rms: Float = 0.1f,
                      ai: VibrationClass? = null, anomaly: Boolean = false, actuator: Boolean = false) =
        TrackerInput(t, state, rms, ai, anomaly, actuator)

    @Test
    fun firstCallWritesHeartbeat() {
        val tr = SystemStateTracker()
        assertEquals(EventType.HEARTBEAT, tr.update(input(0)).single().type)
        assertTrue(tr.update(input(100)).isEmpty())
    }

    @Test
    fun criticalIsCommittedOnlyAfterDebounce() {
        val tr = SystemStateTracker(debounceMs = 500)
        tr.update(input(0))
        assertTrue(tr.update(input(100, VibrationState.CRITICAL, 2f)).isEmpty())
        assertTrue(tr.update(input(400, VibrationState.CRITICAL, 2f)).isEmpty())
        val e = tr.update(input(600, VibrationState.CRITICAL, 2f)).single()
        assertEquals(EventType.CRITICAL, e.type)
        assertEquals(SystemStatus.CRITICAL, tr.status)
        assertTrue(e.message.contains("Норма → Критичний"))
    }

    @Test
    fun shortCriticalBlipDoesNotCreateEvents() {
        val tr = SystemStateTracker(debounceMs = 500)
        tr.update(input(0))
        tr.update(input(100, VibrationState.CRITICAL, 2f))
        assertTrue(tr.update(input(300)).isEmpty())
        assertTrue(tr.update(input(900)).isEmpty())
        assertEquals(SystemStatus.NORMAL, tr.status)
    }

    @Test
    fun aiAnomalyAloneMeansCritical() {
        val tr = SystemStateTracker(debounceMs = 0)
        tr.update(input(0))
        val events = tr.update(input(10, ai = VibrationClass.TAMPER, anomaly = true))
        assertTrue(events.any { it.type == EventType.CRITICAL })
        assertTrue(events.any { it.type == EventType.AI })
    }

    @Test
    fun leavingCriticalIsRecovered() {
        val tr = SystemStateTracker(debounceMs = 0)
        tr.update(input(0))
        tr.update(input(10, VibrationState.CRITICAL, 2f))
        assertEquals(EventType.RECOVERED, tr.update(input(20, VibrationState.ELEVATED, 0.5f)).single().type)
        assertEquals(SystemStatus.WARNING, tr.status)
    }

    @Test
    fun actuatorChangeIsLoggedImmediately() {
        val tr = SystemStateTracker()
        tr.update(input(0))
        assertEquals(EventType.ACTUATOR, tr.update(input(10, actuator = true)).single().type)
    }

    @Test
    fun heartbeatRepeatsWhenNothingHappens() {
        val tr = SystemStateTracker(heartbeatMs = 15_000)
        tr.update(input(0))
        assertTrue(tr.update(input(14_000)).isEmpty())
        assertEquals(EventType.HEARTBEAT, tr.update(input(15_000)).single().type)
    }

    @Test
    fun aiTurningOffIsAlsoAnEvent() {
        val tr = SystemStateTracker(debounceMs = 0)
        tr.update(input(0, ai = VibrationClass.CALM))
        val e = tr.update(input(10, ai = null))
        assertEquals("ШІ-аналіз вимкнено", e.single { it.type == EventType.AI }.message)
    }
}
