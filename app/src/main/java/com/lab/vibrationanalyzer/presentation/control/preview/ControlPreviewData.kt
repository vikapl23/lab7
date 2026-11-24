package com.lab.vibrationanalyzer.presentation.control.preview

import com.lab.vibrationanalyzer.domain.model.ChannelMode
import com.lab.vibrationanalyzer.domain.model.ChannelStatus
import com.lab.vibrationanalyzer.domain.model.CommandSource
import com.lab.vibrationanalyzer.domain.model.ControlCommand
import com.lab.vibrationanalyzer.domain.model.ControlLogEntry
import com.lab.vibrationanalyzer.domain.model.Decision
import com.lab.vibrationanalyzer.domain.model.RemoteControlState
import com.lab.vibrationanalyzer.domain.model.VibrationState
import com.lab.vibrationanalyzer.presentation.control.ControlState

/** Тестові стани для @Preview екрана «Керування». */
internal object ControlPreviewData {
    private const val NOW = 1_732_450_000_000L

    val idle = ControlState(
        rms = 0.21f,
        vibrationState = VibrationState.NORMAL,
        hasFlash = true,
        hasVibrator = true,
        availableModes = listOf(ChannelMode.EVENT_DRIVEN, ChannelMode.POLLING),
        decision = Decision(
            thresholdExceeded = false, torchOn = false, torchSource = null,
            alarmActive = false, alarmSource = null, vibrateNow = false, stopVibration = false,
            reason = "RMS 0.21 < 1.50 — тривоги немає"
        ),
        remote = RemoteControlState(
            status = ChannelStatus.CONNECTED,
            endpoint = "https://demo.firebaseio.com/devices/vibro-15/control.json",
            feedbackEndpoint = "…/status.json",
            commandsReceived = 3, httpRequests = 12, feedbackSent = 3, lastFeedbackOk = true,
            lastCommandAtMs = NOW,
            log = listOf(
                ControlLogEntry(NOW, "Команда: led_status=true"),
                ControlLogEntry(NOW - 4_000, "Немає зв'язку, повтор через 2 с", isError = true)
            )
        )
    )

    val alarm = idle.copy(
        rms = 2.4f,
        vibrationState = VibrationState.CRITICAL,
        torchOn = true,
        aiClass = "Спроба злому 91%",
        aiAnomaly = true,
        vibrationCount = 7,
        decision = Decision(
            thresholdExceeded = true, aiAnomaly = true, torchOn = true, torchSource = CommandSource.AUTO,
            alarmActive = true, alarmSource = CommandSource.AI, vibrateNow = true, stopVibration = false,
            reason = "RMS 2.40 ≥ 1.50 і ШІ бачить злом"
        ),
        remote = idle.remote.copy(command = ControlCommand(ledStatus = true, threshold = 1.2f))
    )
}
