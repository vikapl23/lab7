package com.lab.vibrationanalyzer.domain.model

import com.lab.vibrationanalyzer.domain.engine.SystemStateTracker
import com.lab.vibrationanalyzer.domain.engine.TrackerInput
import com.lab.vibrationanalyzer.domain.model.EventType
import com.lab.vibrationanalyzer.domain.model.SystemStatus
import com.lab.vibrationanalyzer.domain.settings.SystemSettings
import com.lab.vibrationanalyzer.domain.model.AiInsight
import com.lab.vibrationanalyzer.domain.model.VibrationClass
import com.lab.vibrationanalyzer.domain.device.ble.BleConnectionState
import com.lab.vibrationanalyzer.domain.device.ble.BleDevice
import com.lab.vibrationanalyzer.domain.device.ble.IBleConnector
import com.lab.vibrationanalyzer.domain.device.ble.VibroHubProfile
import com.lab.vibrationanalyzer.domain.model.DeviceStatusReport
import com.lab.vibrationanalyzer.domain.repository.EventLog
import com.lab.vibrationanalyzer.domain.model.VibrationReading
import com.lab.vibrationanalyzer.domain.repository.VibrationRepository
import com.lab.vibrationanalyzer.domain.model.StateEvent
import com.lab.vibrationanalyzer.domain.model.RuleAction
import com.lab.vibrationanalyzer.domain.model.RuleFiring
import com.lab.vibrationanalyzer.domain.model.RuleSample
import com.lab.vibrationanalyzer.domain.model.SmartRule
import com.lab.vibrationanalyzer.domain.engine.SmartRuleEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

/** ЛР7. Що оркестратор показує на Dashboard і екрані «Правила». */
data class OrchestratorState(
    val started: Boolean = false,
    val status: SystemStatus = SystemStatus.NORMAL,
    val activeRuleIds: Set<Long> = emptySet(),
    val activeRuleNames: List<String> = emptyList(),
    val firedCount: Int = 0,
    val lastFired: String? = null,
    val lastFiredAtMs: Long? = null,
    val eventsLogged: Int = 0,
    val bleCommandsSent: Int = 0,
    val bleCommandsFailed: Int = 0,
    val lastBleCommand: String? = null,
    val criticalCount: Int = 0
)
