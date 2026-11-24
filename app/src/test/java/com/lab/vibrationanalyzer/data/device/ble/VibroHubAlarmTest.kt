package com.lab.vibrationanalyzer.data.device.ble

import com.lab.vibrationanalyzer.domain.device.ble.VibroHubProfile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** ЛР7. Сирена на віртуальному хабі (команди ALARM:ON / ALARM:OFF). */
class VibroHubAlarmTest {

    @Test
    fun alarmCommandsChangeHubState() {
        val hub = VirtualVibroHub()
        val on = hub.onWrite(VibroHubProfile.COMMAND_UUID, VibroHubProfile.frame(1, VibroHubProfile.CMD_ALARM_ON))
        assertEquals("ACK:1", on.first())
        assertTrue(hub.alarmOn)
        val status = VibroHubProfile.parseStatus(on.last())!!
        assertTrue(status.alarmOn)
        hub.onWrite(VibroHubProfile.COMMAND_UUID, VibroHubProfile.frame(2, VibroHubProfile.CMD_ALARM_OFF))
        assertFalse(hub.alarmOn)
    }

    @Test
    fun oldStatusFormatWithoutAlarmStillParses() {
        val s = VibroHubProfile.parseStatus("STATUS:relay=ON;battery=87;rx=3")!!
        assertFalse(s.alarmOn)
        assertEquals(87, s.batteryPercent)
    }
}
