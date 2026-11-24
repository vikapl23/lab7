package com.lab.vibrationanalyzer.domain.repository

import com.lab.vibrationanalyzer.domain.model.ActuatorReport
import com.lab.vibrationanalyzer.domain.model.ChannelMode
import com.lab.vibrationanalyzer.domain.model.RemoteControlState
import kotlinx.coroutines.flow.StateFlow

/** ЛР4. Дистанційне керування Cloud-to-Device і зворотний зв'язок. */
interface ControlRepository {
    val isConfigured: Boolean
    val availableModes: List<ChannelMode>
    val state: StateFlow<RemoteControlState>
    /** Слухати команди, поки корутину не скасують (з автоперепідключенням). */
    suspend fun listen(mode: ChannelMode)
    suspend fun report(report: ActuatorReport): Result<Unit>
    fun addLog(text: String, isError: Boolean = false)
}
