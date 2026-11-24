package com.lab.vibrationanalyzer.presentation.cloud.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.presentation.common.components.CodeBlock
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** JSON останнього надісланого запису. */
@Composable
fun LastJsonCard(json: String, modifier: Modifier = Modifier) {
    SectionCard(title = "Останній надісланий JSON", icon = Icons.Outlined.DataObject, modifier = modifier) {
        CodeBlock(json)
    }
}

@Preview(showBackground = true)
@Composable
private fun LastJsonCardPreview() {
    VibrationAnalyzerTheme { LastJsonCard("{\"value\":0.42,\"state\":\"NORMAL\"}") }
}
