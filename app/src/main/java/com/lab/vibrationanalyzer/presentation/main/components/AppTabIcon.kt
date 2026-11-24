package com.lab.vibrationanalyzer.presentation.main.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ToggleOn
import androidx.compose.ui.graphics.vector.ImageVector
import com.lab.vibrationanalyzer.presentation.main.AppTab

/** Іконка вкладки (UI-деталь, тому не в AppTab). */
val AppTab.icon: ImageVector
    get() = when (this) {
        AppTab.DASHBOARD -> Icons.Outlined.Dashboard
        AppTab.MONITOR -> Icons.Outlined.MonitorHeart
        AppTab.RULES -> Icons.Outlined.Bolt
        AppTab.CONTROL -> Icons.Outlined.ToggleOn
        AppTab.HUB -> Icons.Outlined.Hub
        AppTab.CLOUD -> Icons.Outlined.Cloud
        AppTab.ANALYTICS -> Icons.Outlined.Analytics
        AppTab.SETTINGS -> Icons.Outlined.Settings
    }
