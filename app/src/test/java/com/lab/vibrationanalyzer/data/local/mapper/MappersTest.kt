package com.lab.vibrationanalyzer.data.local.mapper

import com.lab.vibrationanalyzer.data.local.entity.SmartRuleEntity
import com.lab.vibrationanalyzer.domain.model.SensorRecord
import com.lab.vibrationanalyzer.domain.model.SmartRule
import com.lab.vibrationanalyzer.domain.model.StateEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** ЛР7. Entity (Room) ↔ доменна модель: дані не губляться в обидва боки. */
class MappersTest {

    @Test
    fun stateEventRoundTrip() {
        val e = StateEvent(
            id = 3, timestamp = 10, type = "CRITICAL", status = "CRITICAL", rms = 2.1f,
            aiClass = "tamper", aiConfidence = 0.9f, actuatorOn = true, message = "m", synced = true, syncAttempts = 2
        )
        assertEquals(e, e.toEntity().toDomain())
    }

    @Test
    fun sensorRecordRoundTrip() {
        val r = SensorRecord(id = 5, timestamp = 99, sensorValue = 0.42f, actionTriggered = true)
        assertEquals(r, r.toEntity().toDomain())
    }

    @Test
    fun smartRuleRoundTrip() {
        SmartRule.defaults(nowMs = 7).forEachIndexed { i, rule ->
            val withId = rule.copy(id = i + 1L)
            assertEquals(withId, withId.toEntity().toDomain())
        }
    }

    @Test
    fun unknownEnumNamesAreSkippedNotCrashing() {
        val good = SmartRule.defaults(0).first().toEntity()
        assertNull(good.copy(metric = "TEMPERATURE").toDomain())
        assertNull(good.copy(operator = "~").toDomain())
        assertNull(good.copy(action = "EXPLODE").toDomain())
        assertEquals(SmartRuleEntity::class, good::class)
    }
}
