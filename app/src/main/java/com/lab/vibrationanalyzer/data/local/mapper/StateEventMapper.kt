package com.lab.vibrationanalyzer.data.local.mapper

import com.lab.vibrationanalyzer.data.local.entity.StateEventEntity
import com.lab.vibrationanalyzer.domain.model.StateEvent

/** Domain → рядок Room. */
fun StateEvent.toEntity() = StateEventEntity(
    id = id, timestamp = timestamp, type = type, status = status, rms = rms,
    aiClass = aiClass, aiConfidence = aiConfidence, actuatorOn = actuatorOn,
    message = message, synced = synced, syncAttempts = syncAttempts
)

/** Рядок Room → domain. */
fun StateEventEntity.toDomain() = StateEvent(
    id = id, timestamp = timestamp, type = type, status = status, rms = rms,
    aiClass = aiClass, aiConfidence = aiConfidence, actuatorOn = actuatorOn,
    message = message, synced = synced, syncAttempts = syncAttempts
)
