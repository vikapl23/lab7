package com.lab.vibrationanalyzer.domain.model

import com.lab.vibrationanalyzer.domain.model.ChannelMode
import com.lab.vibrationanalyzer.domain.model.ControlCommand

/** Один рядок журналу керування. */
data class ControlLogEntry(val timeMs: Long, val text: String, val isError: Boolean = false)

/** Усе, що репозиторій знає про дистанційне керування. */
data class RemoteControlState(
    val status: ChannelStatus = ChannelStatus.STOPPED,
    val mode: ChannelMode = ChannelMode.EVENT_DRIVEN,
    val endpoint: String = "",
    val feedbackEndpoint: String = "",
    val command: ControlCommand = ControlCommand(),
    val lastCommandAtMs: Long? = null,
    val lastRaw: String? = null,
    val commandsReceived: Int = 0,
    /** Скільки HTTP-запитів зроблено: SSE — 1 на з'єднання, Polling — 1 на кожне опитування. */
    val httpRequests: Int = 0,
    val feedbackSent: Int = 0,
    val lastFeedbackOk: Boolean? = null,
    val lastError: String? = null,
    val log: List<ControlLogEntry> = emptyList()   // найновіші зверху
)
