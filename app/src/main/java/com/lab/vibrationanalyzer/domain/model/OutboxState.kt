package com.lab.vibrationanalyzer.domain.model

import com.lab.vibrationanalyzer.domain.repository.EventOutbox
import com.lab.vibrationanalyzer.domain.device.INetworkMonitor
import com.lab.vibrationanalyzer.domain.model.DeviceStatusReport
import com.lab.vibrationanalyzer.data.remote.source.EventReport
import com.lab.vibrationanalyzer.data.remote.source.IEventUploader
import com.lab.vibrationanalyzer.domain.model.StateEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** ЛР7. Стан синхронізації журналу подій — показується на Dashboard. */
data class OutboxState(
    val backendName: String = "",
    val endpoint: String = "",
    val online: Boolean = false,
    val pending: Int = 0,              // скільки подій у БД ще не відправлено
    val syncing: Boolean = false,
    val sentTotal: Int = 0,
    val lastSyncAtMs: Long? = null,
    val lastBatchSize: Int = 0,
    val lastError: String? = null,
    val failedAttempts: Int = 0,
    val nextRetryInMs: Long? = null
)
