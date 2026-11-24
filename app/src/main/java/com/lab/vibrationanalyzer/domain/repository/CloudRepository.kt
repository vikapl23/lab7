package com.lab.vibrationanalyzer.domain.repository

import com.lab.vibrationanalyzer.domain.engine.SyncPolicy
import com.lab.vibrationanalyzer.domain.model.CloudSyncState
import com.lab.vibrationanalyzer.domain.model.OfferResult
import com.lab.vibrationanalyzer.domain.model.SensorData
import kotlinx.coroutines.flow.StateFlow

/** ЛР3. Відправка відліків у хмару з чергою Pending на час без мережі. */
interface CloudRepository {
    val state: StateFlow<CloudSyncState>
    /** Правило «коли відправляти» (інтервал і Δ можна змінювати з екрана «Хмара»). */
    val policy: SyncPolicy
    /** id пристрою у хмарі (devices/<id>). */
    val deviceId: String
    /** true — дані йдуть на тестовий REST API, а не у Firebase. */
    val usingMockApi: Boolean
    suspend fun offer(data: SensorData): OfferResult
    suspend fun flushPending(): Int
    fun onNetworkLost()
}
