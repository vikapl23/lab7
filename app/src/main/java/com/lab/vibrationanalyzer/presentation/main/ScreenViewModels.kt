package com.lab.vibrationanalyzer.presentation.main

import com.lab.vibrationanalyzer.presentation.ai.AiViewModel
import com.lab.vibrationanalyzer.presentation.analytics.AnalyticsViewModel
import com.lab.vibrationanalyzer.presentation.cloud.CloudViewModel
import com.lab.vibrationanalyzer.presentation.control.ControlViewModel
import com.lab.vibrationanalyzer.presentation.dashboard.DashboardViewModel
import com.lab.vibrationanalyzer.presentation.hub.HubViewModel
import com.lab.vibrationanalyzer.presentation.monitor.MonitorViewModel
import com.lab.vibrationanalyzer.presentation.rules.RulesViewModel
import com.lab.vibrationanalyzer.presentation.settings.SettingsViewModel

/**
 * ViewModel усіх вкладок. Їх створює Hilt в Activity (`by viewModels()`), щоб конвеєр
 * сенсор → ШІ → БД → хмара → актуатор працював з першої секунди, а не лише після відкриття вкладки.
 */
class ScreenViewModels(
    val dashboard: DashboardViewModel,
    val monitor: MonitorViewModel,
    val ai: AiViewModel,
    val rules: RulesViewModel,
    val control: ControlViewModel,
    val hub: HubViewModel,
    val cloud: CloudViewModel,
    val analytics: AnalyticsViewModel,
    val settings: SettingsViewModel
)
