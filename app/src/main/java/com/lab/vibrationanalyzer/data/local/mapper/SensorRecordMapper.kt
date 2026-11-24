package com.lab.vibrationanalyzer.data.local.mapper

import com.lab.vibrationanalyzer.data.local.entity.SensorRecordEntity
import com.lab.vibrationanalyzer.domain.model.SensorRecord

fun SensorRecord.toEntity() = SensorRecordEntity(
    id = id, timestamp = timestamp, sensorValue = sensorValue, actionTriggered = actionTriggered
)

fun SensorRecordEntity.toDomain() = SensorRecord(
    id = id, timestamp = timestamp, sensorValue = sensorValue, actionTriggered = actionTriggered
)
