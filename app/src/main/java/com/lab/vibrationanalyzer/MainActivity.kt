package com.lab.vibrationanalyzer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lab.vibrationanalyzer.presentation.ai.AiViewModel
import com.lab.vibrationanalyzer.presentation.analytics.AnalyticsScreen
import com.lab.vibrationanalyzer.presentation.analytics.AnalyticsViewModel
import com.lab.vibrationanalyzer.presentation.cloud.CloudEvent
import com.lab.vibrationanalyzer.presentation.cloud.CloudScreen
import com.lab.vibrationanalyzer.presentation.cloud.CloudViewModel
import com.lab.vibrationanalyzer.presentation.control.ControlEvent
import com.lab.vibrationanalyzer.presentation.control.ControlScreen
import com.lab.vibrationanalyzer.presentation.control.ControlViewModel
import com.lab.vibrationanalyzer.presentation.dashboard.DashboardScreen
import com.lab.vibrationanalyzer.presentation.dashboard.DashboardViewModel
import com.lab.vibrationanalyzer.presentation.hub.HubScreen
import com.lab.vibrationanalyzer.presentation.hub.HubViewModel
import com.lab.vibrationanalyzer.presentation.monitor.MonitorAction
import com.lab.vibrationanalyzer.presentation.monitor.MonitorScreen
import com.lab.vibrationanalyzer.presentation.monitor.MonitorViewModel
import com.lab.vibrationanalyzer.presentation.rules.RulesScreen
import com.lab.vibrationanalyzer.presentation.rules.RulesViewModel
import com.lab.vibrationanalyzer.domain.system.SmartSystemOrchestrator
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/**
 * Показує екрани і перетворює події життєвого циклу на Action. Логіки тут немає.
 *
 * ЛР7 (Manual DI): усі ViewModel створює фабрика з AppContainer —
 * `by viewModels { container.viewModelFactory }`. Activity не знає, з чого вони складаються.
 */
class MainActivity : ComponentActivity() {

    private val container get() = (application as SmartVibrationApp).container

    // Ті самі ViewModel переживають поворот екрана
    private val dashboardVm: DashboardViewModel by viewModels { container.viewModelFactory }   // ЛР7
    private val monitorVm: MonitorViewModel by viewModels { container.viewModelFactory }
    private val rulesVm: RulesViewModel by viewModels { container.viewModelFactory }           // ЛР7
    private val hubVm: HubViewModel by viewModels { container.viewModelFactory }
    private val cloudVm: CloudViewModel by viewModels { container.viewModelFactory }           // ЛР3
    private val controlVm: ControlViewModel by viewModels { container.viewModelFactory }       // ЛР4
    private val sensorVm: AnalyticsViewModel by viewModels { container.viewModelFactory }         // ЛР5
    private val aiVm: AiViewModel by viewModels { container.viewModelFactory }                 // ЛР6

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Звертаємось до всіх ViewModel одразу, щоб конвеєр (сенсор → ШІ → БД → хмара → актуатор)
        // працював з першої секунди, а не лише після відкриття відповідної вкладки
        listOf(dashboardVm, monitorVm, rulesVm, hubVm, cloudVm, controlVm, sensorVm, aiVm)
        setContent {
            VibrationAnalyzerTheme {
                AppScaffold(
                    dashboardVm, monitorVm, rulesVm, hubVm, cloudVm, controlVm, sensorVm, aiVm,
                    container.orchestrator
                )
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

/** Вкладки додатка. Dashboard (ЛР7) — перша, решта — модулі попередніх лабораторних. */
private enum class AppTab(val title: String) {
    DASHBOARD("🏠 Dashboard"),
    MONITOR("📈 Монітор"),
    RULES("⚡ Правила"),
    CONTROL("🎛️ Керування"),
    HUB("📡 Смарт-хаб"),
    CLOUD("☁️ Хмара"),
    ANALYTICS("📊 Аналітика")
}

@Composable
private fun AppScaffold(
    dashboardVm: DashboardViewModel,
    monitorVm: MonitorViewModel,
    rulesVm: RulesViewModel,
    hubVm: HubViewModel,
    cloudVm: CloudViewModel,
    controlVm: ControlViewModel,
    sensorVm: AnalyticsViewModel,
    aiVm: AiViewModel,
    orchestrator: SmartSystemOrchestrator
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val snackbarHost = remember { SnackbarHostState() }

    // ЛР3: повідомлення хмари («Немає інтернету…») показуємо як Snackbar на будь-якій вкладці
    LaunchedEffect(Unit) {
        cloudVm.events.collect { event ->
            when (event) {
                is CloudEvent.ShowSnackbar -> snackbarHost.showSnackbar(event.text)
            }
        }
    }
    // ЛР4: повідомлення про тривогу теж видно на будь-якій вкладці
    LaunchedEffect(Unit) {
        controlVm.events.collect { event ->
            when (event) {
                is ControlEvent.ShowSnackbar -> snackbarHost.showSnackbar(event.text)
            }
        }
    }
    // ЛР7: спрацювання smart-правил і критичний стан
    LaunchedEffect(Unit) {
        orchestrator.messages.collect { snackbarHost.showSnackbar(it) }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHost) },
        topBar = {
            // 7 вкладок не влазять у нижню навігацію, тому — прокручуваний ряд вкладок угорі
            ScrollableTabRow(
                selectedTabIndex = tab,
                edgePadding = 8.dp,
                modifier = Modifier.statusBarsPadding()
            ) {
                AppTab.entries.forEachIndexed { index, t ->
                    Tab(selected = tab == index, onClick = { tab = index }, text = { Text(t.title) })
                }
            }
        }
    ) { innerPadding ->
        val m = Modifier.padding(innerPadding)
        when (AppTab.entries[tab]) {
            AppTab.DASHBOARD -> DashboardScreen(dashboardVm, controlVm, m)
            AppTab.MONITOR -> MonitorScreen(monitorVm, aiVm, m)
            AppTab.RULES -> RulesScreen(rulesVm, m)
            AppTab.CONTROL -> ControlScreen(controlVm, m)
            AppTab.HUB -> HubScreen(hubVm, m)
            AppTab.CLOUD -> CloudScreen(cloudVm, m)
            AppTab.ANALYTICS -> AnalyticsScreen(sensorVm, m)
        }
    }
}
