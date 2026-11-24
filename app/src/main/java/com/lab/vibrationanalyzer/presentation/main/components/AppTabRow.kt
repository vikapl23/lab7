package com.lab.vibrationanalyzer.presentation.main.components

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.presentation.main.AppTab
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** 8 вкладок не влазять у нижню навігацію, тому — прокручуваний ряд вкладок з іконками. */
@Composable
fun AppTabRow(selected: AppTab, onSelect: (AppTab) -> Unit, modifier: Modifier = Modifier) {
    ScrollableTabRow(
        selectedTabIndex = selected.ordinal,
        edgePadding = 8.dp,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        AppTab.entries.forEach { tab ->
            Tab(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                text = { Text(tab.title, style = MaterialTheme.typography.labelLarge) },
                icon = { Icon(tab.icon, contentDescription = null) },
                selectedContentColor = MaterialTheme.colorScheme.primary,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AppTabRowPreview() {
    VibrationAnalyzerTheme { AppTabRow(AppTab.MONITOR, onSelect = {}) }
}
