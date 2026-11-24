package com.lab.vibrationanalyzer.presentation.cloud.components

import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.domain.model.CloudRecord
import com.lab.vibrationanalyzer.presentation.cloud.preview.CloudPreviewData
import com.lab.vibrationanalyzer.presentation.common.format.formatTime
import com.lab.vibrationanalyzer.presentation.theme.AppTextStyles
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Один запис журналу відправок: ✓ / ⏳ / ✗, час, причина, значення. */
@Composable
fun SyncLogRow(r: CloudRecord, modifier: Modifier = Modifier) {
    val (mark, color) = when (r.result) {
        CloudRecord.Result.SENT -> "✓" to StatusColors.Normal
        CloudRecord.Result.PENDING -> "⏳" to StatusColors.Warning
        CloudRecord.Result.FAILED -> "✗" to StatusColors.Critical
    }
    val d = r.data
    Column(modifier) {
        Text("$mark ${formatTime(d.timestamp)} · ${r.reason} · RMS=%.2f".format(d.value), color = color, style = AppTextStyles.code)
        Text(
            "  x=%+.2f y=%+.2f z=%+.2f".format(d.x, d.y, d.z) + when (r.result) {
                CloudRecord.Result.SENT -> "  id=${r.remoteId}"
                CloudRecord.Result.PENDING -> "  Pending"
                CloudRecord.Result.FAILED -> "  ${r.error ?: ""}"
            },
            style = AppTextStyles.code,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SyncLogRowPreview() {
    VibrationAnalyzerTheme { Column { CloudPreviewData.log.forEach { SyncLogRow(it) } } }
}
