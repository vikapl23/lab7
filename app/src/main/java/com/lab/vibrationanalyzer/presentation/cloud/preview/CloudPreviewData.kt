package com.lab.vibrationanalyzer.presentation.cloud.preview

import com.lab.vibrationanalyzer.domain.model.CloudRecord
import com.lab.vibrationanalyzer.domain.model.CloudSyncState
import com.lab.vibrationanalyzer.domain.model.SensorData
import com.lab.vibrationanalyzer.domain.model.SyncStatus
import com.lab.vibrationanalyzer.presentation.cloud.CloudState

/** Тестові стани для @Preview екрана «Хмара». */
internal object CloudPreviewData {
    private const val NOW = 1_732_450_000_000L

    private fun data(t: Long, rms: Float) =
        SensorData("vibro-15", t, SensorData.TYPE_ACCELEROMETER, rms, 0.12f, -0.05f, 9.8f, "NORMAL", 12.5f)

    val log = listOf(
        CloudRecord(data(NOW, 0.42f), "таймер", CloudRecord.Result.SENT, remoteId = "-NxA1"),
        CloudRecord(data(NOW - 5_000, 0.40f), "зміна Δ", CloudRecord.Result.PENDING),
        CloudRecord(data(NOW - 9_000, 0.38f), "таймер", CloudRecord.Result.FAILED, error = "Something went wrong")
    )

    val synced = CloudState(
        sync = CloudSyncState(
            backendName = "Firebase Realtime Database (REST)",
            endpoint = "https://demo.firebaseio.com/devices/vibro-15/telemetry.json",
            status = SyncStatus.SYNCED,
            lastRequestOk = true,
            sentCount = 128, failedCount = 2, pendingCount = 1,
            lastSentAtMs = NOW,
            log = log
        ),
        deviceId = "vibro-15",
        lastJson = "{\"deviceId\":\"vibro-15\",\"value\":0.42,\"state\":\"NORMAL\"}"
    )

    val offline = synced.copy(
        isOnline = false,
        usingMockApi = true,
        sync = synced.sync.copy(status = SyncStatus.PENDING, lastRequestOk = false, pendingCount = 14, lastError = "Немає інтернету")
    )
}
