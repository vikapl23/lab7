package com.lab.vibrationanalyzer.data.remote.source

import com.lab.vibrationanalyzer.domain.model.ChannelMode

import com.lab.vibrationanalyzer.domain.model.ActuatorReport
import com.lab.vibrationanalyzer.domain.model.ControlCommand
import kotlinx.coroutines.flow.Flow

/** Що приходить з каналу команд. */
sealed interface ControlUpdate {
    /** З'єднання встановлено (SSE) або перший запит успішний (Polling). */
    data object Connected : ControlUpdate

    /** Зв'язок із сервером втрачено, але канал сам перепідключиться (Firebase SDK). */
    data class Disconnected(val reason: String) : ControlUpdate

    /** Виконано один HTTP-запит опитування (лише Polling). */
    data object Polled : ControlUpdate

    /** Нове значення гілки control. raw — JSON події для журналу. */
    data class Command(val command: ControlCommand, val raw: String) : ControlUpdate
}

/**
 * ЛР4. Джерело команд Cloud-to-Device. Flow живе, поки його збирають;
 * при помилці мережі Flow завершується винятком, а перепідключення робить репозиторій.
 */
interface ICloudCommandSource {
    val mode: ChannelMode
    val endpoint: String
    fun updates(): Flow<ControlUpdate>
}

/** ЛР4. Зворотний зв'язок: запис фактичного стану актуаторів у хмару. */
interface IActuatorFeedback {
    val endpoint: String
    suspend fun report(report: ActuatorReport)
}
