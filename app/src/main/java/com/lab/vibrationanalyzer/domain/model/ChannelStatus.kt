package com.lab.vibrationanalyzer.domain.model

import com.lab.vibrationanalyzer.domain.model.ActuatorReport
import com.lab.vibrationanalyzer.domain.model.ControlCommand
import com.lab.vibrationanalyzer.domain.model.ChannelMode
import com.lab.vibrationanalyzer.data.remote.source.IActuatorFeedback
import com.lab.vibrationanalyzer.data.remote.source.ICloudCommandSource
import com.lab.vibrationanalyzer.data.remote.source.ControlUpdate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** ЛР4. Стан каналу команд з хмари. */
enum class ChannelStatus(val title: String) {
    NOT_CONFIGURED("Firebase не налаштовано"),
    STOPPED("Вимкнено"),
    CONNECTING("Підключення…"),
    CONNECTED("Підключено, чекаємо команд"),
    RECONNECTING("Немає зв'язку, повторна спроба…")
}
