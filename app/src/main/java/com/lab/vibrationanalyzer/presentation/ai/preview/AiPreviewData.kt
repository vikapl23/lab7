package com.lab.vibrationanalyzer.presentation.ai.preview

import com.lab.vibrationanalyzer.domain.model.AiInsight
import com.lab.vibrationanalyzer.domain.model.VibrationClass
import com.lab.vibrationanalyzer.presentation.ai.AiState

/** Тестові стани для @Preview блоку «AI Insights». */
internal object AiPreviewData {
    val buffering = AiState(modelLoaded = true, modelDescription = "vibration_model.tflite · 4 класи", bufferedFrames = 30)

    val tamper = buffering.copy(
        bufferedFrames = 50,
        avgInferenceMs = 0.42f,
        thread = "DefaultDispatcher-worker-2",
        insight = AiInsight(
            top = VibrationClass.TAMPER,
            confidence = 0.91f,
            probabilities = mapOf(
                VibrationClass.CALM to 0.02f,
                VibrationClass.TOUCH to 0.03f,
                VibrationClass.MACHINE to 0.04f,
                VibrationClass.TAMPER to 0.91f
            ),
            rawTop = VibrationClass.TAMPER,
            anomaly = true,
            highActivity = true,
            inferenceMs = 0.38f,
            timestampMs = 0,
            count = 128
        )
    )

    val error = AiState(error = "Модель ШІ недоступна: працюють лише порогові правила")
}
