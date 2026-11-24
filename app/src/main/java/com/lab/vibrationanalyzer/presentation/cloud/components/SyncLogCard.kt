package com.lab.vibrationanalyzer.presentation.cloud.components

import com.lab.vibrationanalyzer.presentation.main.components.icon

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.domain.model.CloudRecord
import com.lab.vibrationanalyzer.presentation.cloud.preview.CloudPreviewData
import com.lab.vibrationanalyzer.presentation.common.components.EmptyHint
import com.lab.vibrationanalyzer.presentation.common.components.SectionCard
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Журнал відправок у хмару (найновіші зверху). */
@Composable
fun SyncLogCard(log: List<CloudRecord>, modifier: Modifier = Modifier) {
    SectionCard(title = "Журнал відправок", icon = Icons.Outlined.ReceiptLong, modifier = modifier) {
        if (log.isEmpty()) EmptyHint("Поки порожньо")
        log.forEachIndexed { i, r ->
            if (i > 0) HorizontalDivider(Modifier.padding(vertical = 2.dp))
            SyncLogRow(r)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SyncLogCardPreview() {
    VibrationAnalyzerTheme { SyncLogCard(CloudPreviewData.log) }
}
