package com.lab.vibrationanalyzer.domain.repository

import com.lab.vibrationanalyzer.domain.model.OutboxState
import kotlinx.coroutines.flow.StateFlow

/** ЛР7. Фонова синхронізація журналу подій «БД → хмара» (Transactional Outbox). */
interface EventSyncRepository {
    val state: StateFlow<OutboxState>
    fun start()
    /** Запустити відправку черги зараз (кнопка або правило CLOUD_ALERT). */
    fun requestSync()
}
