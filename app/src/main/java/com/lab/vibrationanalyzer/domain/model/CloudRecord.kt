package com.lab.vibrationanalyzer.domain.model


/** Один рядок журналу відправок на екрані «Хмара». */
data class CloudRecord(
    val data: SensorData,
    val reason: String,          // «таймер», «зміна Δ», «з черги»…
    val result: Result,
    val remoteId: String? = null,
    val error: String? = null
) {
    enum class Result { SENT, PENDING, FAILED }
}
