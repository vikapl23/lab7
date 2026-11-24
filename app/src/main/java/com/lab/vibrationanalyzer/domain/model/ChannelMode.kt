package com.lab.vibrationanalyzer.domain.model

import com.lab.vibrationanalyzer.domain.model.ActuatorReport
import com.lab.vibrationanalyzer.domain.model.ControlCommand
import kotlinx.coroutines.flow.Flow

/** ЛР4. Як додаток дізнається про нові команди з хмари. */
enum class ChannelMode(val title: String, val short: String) {
    /** Event-driven через Firebase SDK: ValueEventListener (потрібен google-services.json). */
    FIREBASE_SDK("Event-driven: ValueEventListener (Firebase SDK)", "SDK"),
    /** Event-driven через REST: потік подій Server-Sent Events (досить cloud.url). */
    EVENT_DRIVEN("Event-driven: потік подій REST (SSE)", "SSE"),
    /** Циклічне опитування для порівняння. */
    POLLING("Polling: GET-запит кожні 2 с", "Polling")
}
