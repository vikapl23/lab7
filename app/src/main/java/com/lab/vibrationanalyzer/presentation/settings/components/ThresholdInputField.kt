package com.lab.vibrationanalyzer.presentation.settings.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.domain.model.ThresholdField
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/**
 * Поле введення одного порогу. Клавіатура — лише цифри (Decimal або Number),
 * зайві символи відсікає ViewModel (ThresholdInputParser.sanitizeTyping),
 * а помилка діапазону показується червоним під полем.
 */
@Composable
fun ThresholdInputField(
    field: ThresholdField,
    value: String,
    error: String?,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Next
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text("${field.title}, ${field.unit}") },
        supportingText = { Text(error ?: "${field.hint}. Допустимо: ${field.rangeText}") },
        isError = error != null,
        trailingIcon = if (error != null) {
            { Icon(Icons.Outlined.ErrorOutline, contentDescription = "Помилка") }
        } else null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (field.isInteger) KeyboardType.Number else KeyboardType.Decimal,
            imeAction = imeAction
        )
    )
}

@Preview(showBackground = true)
@Composable
private fun ThresholdInputFieldPreview() {
    VibrationAnalyzerTheme { ThresholdInputField(ThresholdField.CRITICAL_RMS, "1.5", error = null, onValueChange = {}) }
}

@Preview(showBackground = true)
@Composable
private fun ThresholdInputFieldErrorPreview() {
    VibrationAnalyzerTheme {
        ThresholdInputField(ThresholdField.WARNING_RMS, "9", error = "Допустимо від 0.1 до 4.5 м/с²", onValueChange = {})
    }
}
