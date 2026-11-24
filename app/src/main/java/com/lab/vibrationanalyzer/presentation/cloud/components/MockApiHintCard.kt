package com.lab.vibrationanalyzer.presentation.cloud.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.presentation.common.components.EmptyHint
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Підказка: Firebase не налаштовано — дані йдуть на тестовий REST API. */
@Composable
fun MockApiHintCard(modifier: Modifier = Modifier) {
    SectionCard(title = "Тестовий режим", icon = Icons.Outlined.Info, accent = StatusColors.Warning, modifier = modifier) {
        EmptyHint(
            "Firebase не налаштовано (cloud.url у local.properties порожній), тому дані йдуть " +
                "на тестовий REST API JSONPlaceholder. Він приймає POST, але нічого не зберігає."
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MockApiHintCardPreview() {
    VibrationAnalyzerTheme { MockApiHintCard() }
}
