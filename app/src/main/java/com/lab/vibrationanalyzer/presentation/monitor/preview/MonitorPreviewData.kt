package com.lab.vibrationanalyzer.presentation.monitor.preview

import com.lab.vibrationanalyzer.domain.model.SyncStatus
import com.lab.vibrationanalyzer.domain.model.VibrationSnapshot
import com.lab.vibrationanalyzer.domain.model.VibrationState
import com.lab.vibrationanalyzer.presentation.monitor.MonitorState

/** Тестові стани для @Preview екрана «Монітор». */
internal object MonitorPreviewData {
    val snapshot = VibrationSnapshot(
        x = 0.42f, y = -0.18f, z = 9.79f,
        magnitude = 9.81f, dynamic = 0.35f, rms = 0.48f, peak = 1.12f,
        state = VibrationState.ELEVATED,
        wearPercent = 37.5f,
        history = listOf(0.1f, 0.2f, 0.35f, 0.3f, 0.6f, 0.9f, 0.7f, 0.5f, 1.2f, 1.6f, 1.1f, 0.8f, 0.4f, 0.45f)
    )

    val running = MonitorState(
        isRunning = true,
        snapshot = snapshot,
        cloudStatus = SyncStatus.SYNCED,
        cloudOk = true,
        noiseFilterDescription = "медіана з 5 відліків",
        rawX = 3.9f,
        spikesInjected = 2
    )

    val simulation = running.copy(simulationEnabled = true, simulatedWear = 0.8f)

    val noSensor = MonitorState(sensorAvailable = false)
}
