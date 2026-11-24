package com.lab.vibrationanalyzer.domain.model

import com.lab.vibrationanalyzer.domain.model.SystemStatus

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
