package com.lab.vibrationanalyzer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.lab.vibrationanalyzer.presentation.ai.AiViewModel
import com.lab.vibrationanalyzer.presentation.analytics.AnalyticsViewModel
import com.lab.vibrationanalyzer.presentation.cloud.CloudViewModel
import com.lab.vibrationanalyzer.presentation.control.ControlViewModel
import com.lab.vibrationanalyzer.presentation.dashboard.DashboardViewModel
import com.lab.vibrationanalyzer.presentation.hub.HubViewModel
import com.lab.vibrationanalyzer.presentation.main.MainScreen
import com.lab.vibrationanalyzer.presentation.main.MainViewModel
import com.lab.vibrationanalyzer.presentation.main.ScreenViewModels
import com.lab.vibrationanalyzer.presentation.monitor.MonitorAction
import com.lab.vibrationanalyzer.presentation.monitor.MonitorViewModel
import com.lab.vibrationanalyzer.presentation.rules.RulesViewModel
import com.lab.vibrationanalyzer.presentation.settings.SettingsViewModel
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Показує екрани і перетворює події життєвого циклу на Action. Логіки тут немає.
 *
 * ЛР7 (Hilt): @AndroidEntryPoint + `by viewModels()` — Hilt сам створює кожен @HiltViewModel
 * з усіма залежностями. Activity не знає, з чого вони складаються.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val mainVm: MainViewModel by viewModels()
    private val dashboardVm: DashboardViewModel by viewModels()
    private val monitorVm: MonitorViewModel by viewModels()
    private val aiVm: AiViewModel by viewModels()
    private val rulesVm: RulesViewModel by viewModels()
    private val controlVm: ControlViewModel by viewModels()
    private val hubVm: HubViewModel by viewModels()
    private val cloudVm: CloudViewModel by viewModels()
    private val analyticsVm: AnalyticsViewModel by viewModels()
    private val settingsVm: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Звертаємось до всіх ViewModel одразу, щоб конвеєр працював з першої секунди
        val vms = ScreenViewModels(
            dashboard = dashboardVm,
            monitor = monitorVm,
            ai = aiVm,
            rules = rulesVm,
            control = controlVm,
            hub = hubVm,
            cloud = cloudVm,
            analytics = analyticsVm,
            settings = settingsVm
        )
        setContent {
            VibrationAnalyzerTheme {
                MainScreen(mainVm, vms)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        monitorVm.onAction(MonitorAction.Start)   // екран видно → слухаємо сенсор
    }

    override fun onPause() {
        monitorVm.onAction(MonitorAction.Stop)    // екран сховано → відписуємось, економимо батарею
        super.onPause()
    }
}
