package com.lab.vibrationanalyzer.domain.engine

import com.lab.vibrationanalyzer.domain.model.EventType
import com.lab.vibrationanalyzer.domain.model.SystemStatus

import com.lab.vibrationanalyzer.domain.model.VibrationClass
import com.lab.vibrationanalyzer.domain.model.VibrationState

/** Вхід трекера на один момент часу. */
data class TrackerInput(
    val nowMs: Long,
    val vibrationState: VibrationState,
    val rms: Float,
    val aiClass: VibrationClass? = null,
    val aiAnomaly: Boolean = false,
    val actuatorOn: Boolean = false
)

/** Що варто записати в журнал. */
data class TrackerEvent(val type: EventType, val status: SystemStatus, val message: String)

/**
 * ЛР7. Вирішує, КОЛИ писати подію в БД. Сенсор дає 50 відліків/с, а в журнал мають
 * потрапляти лише важливі моменти:
 *  - зміна загального стану (NORMAL ↔ WARNING ↔ CRITICAL), але лише якщо новий стан
 *    протримався [debounceMs] — одиночний викид не породжує пару подій «критичний/норма»;
 *  - зміна класу моделі ШІ (теж з debounce);
 *  - увімкнення/вимкнення актуатора;
 *  - «пульс» раз на [heartbeatMs], якщо нічого не відбувається: видно, що система жива,
 *    а при тесті «Втрата зв'язку» в БД накопичуються записи, які потім підуть у хмару.
 *
 * Чистий Kotlin — перевіряється SystemStateTrackerTest.
 */
class SystemStateTracker(
    debounceMs: Long = 500L,
    private val heartbeatMs: Long = 15_000L
) {
    var status: SystemStatus = SystemStatus.NORMAL
        private set

    /** Скільки новий стан має протриматися, мс. ЛР7: задає користувач (поле «Підтвердження стану»). */
    var debounceMs: Long = debounceMs.coerceAtLeast(0L)
        set(value) {
            field = value.coerceAtLeast(0L)
        }

    private var candidate: SystemStatus? = null
    private var candidateSince = 0L

    private var aiClass: VibrationClass? = null
    private var aiCandidate: VibrationClass? = null
    private var hasAiCandidate = false     // окремий прапорець: null теж може бути кандидатом
    private var aiCandidateSince = 0L

    private var actuatorOn = false
    private var lastEventAt: Long? = null

    fun update(input: TrackerInput): List<TrackerEvent> {
        val now = input.nowMs
        val events = ArrayList<TrackerEvent>(2)

        // 1. Загальний стан з debounce
        val raw = rawStatus(input)
        if (raw == status) {
            candidate = null
        } else {
            if (candidate != raw) {
                candidate = raw
                candidateSince = now
            }
            if (now - candidateSince >= debounceMs) {
                val previous = status
                status = raw
                candidate = null
                events += statusEvent(previous, raw, input)
            }
        }

        // 2. Клас ШІ з debounce (null = ШІ вимкнено — теж стан)
        if (input.aiClass == aiClass) {
            hasAiCandidate = false
        } else {
            if (!hasAiCandidate || aiCandidate != input.aiClass) {
                aiCandidate = input.aiClass
                hasAiCandidate = true
                aiCandidateSince = now
            }
            if (now - aiCandidateSince >= debounceMs) {
                aiClass = input.aiClass
                hasAiCandidate = false
                events += TrackerEvent(
                    EventType.AI, status,
                    input.aiClass?.let { "ШІ: ${it.emoji} ${it.title}" } ?: "ШІ-аналіз вимкнено"
                )
            }
        }

        // 3. Актуатор (без debounce: подія тривоги важлива, а DecisionEngine вже має гістерезис)
        if (input.actuatorOn != actuatorOn) {
            actuatorOn = input.actuatorOn
            events += TrackerEvent(
                EventType.ACTUATOR, status,
                if (actuatorOn) "Актуатори УВІМКНЕНО" else "Актуатори вимкнено"
            )
        }

        // 4. Пульс
        val last = lastEventAt
        if (events.isEmpty() && (last == null || now - last >= heartbeatMs)) {
            events += TrackerEvent(
                EventType.HEARTBEAT, status,
                "Стан: ${status.title}, RMS %.2f м/с²".format(input.rms)
            )
        }
        if (events.isNotEmpty()) lastEventAt = now
        return events
    }

    private fun rawStatus(input: TrackerInput): SystemStatus = when {
        input.vibrationState == VibrationState.CRITICAL || input.aiAnomaly -> SystemStatus.CRITICAL
        input.vibrationState == VibrationState.ELEVATED || input.aiClass == VibrationClass.MACHINE -> SystemStatus.WARNING
        else -> SystemStatus.NORMAL
    }

    private fun statusEvent(from: SystemStatus, to: SystemStatus, input: TrackerInput): TrackerEvent {
        val why = buildList {
            if (input.vibrationState != VibrationState.NORMAL) add("RMS %.2f м/с² (${input.vibrationState.title})".format(input.rms))
            if (input.aiAnomaly) add("ШІ: спроба злому")
            else if (input.aiClass == VibrationClass.MACHINE) add("ШІ: робоча вібрація")
        }.joinToString(", ").ifEmpty { "RMS %.2f м/с²".format(input.rms) }
        val type = when {
            to == SystemStatus.CRITICAL -> EventType.CRITICAL
            from == SystemStatus.CRITICAL -> EventType.RECOVERED
            else -> EventType.STATUS
        }
        return TrackerEvent(type, to, "${from.title} → ${to.title}: $why")
    }

    fun reset() {
        status = SystemStatus.NORMAL
        candidate = null
        aiClass = null
        hasAiCandidate = false
        actuatorOn = false
        lastEventAt = null
    }
}
