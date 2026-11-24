package com.lab.vibrationanalyzer.presentation.main.components

import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.presentation.common.components.IconBadge
import com.lab.vibrationanalyzer.presentation.main.AppTab
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Верхня панель: логотип, назва додатка і вкладки. */
@Composable
fun AppTopBar(selected: AppTab, onSelect: (AppTab) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.statusBarsPadding()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBadge(Icons.Outlined.Vibration, MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Vibration Analyzer", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Smart-система · варіант 15",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        AppTabRow(selected, onSelect)
    }
}

@Preview(showBackground = true)
@Composable
private fun AppTopBarPreview() {
    VibrationAnalyzerTheme { AppTopBar(AppTab.DASHBOARD, onSelect = {}) }
}
