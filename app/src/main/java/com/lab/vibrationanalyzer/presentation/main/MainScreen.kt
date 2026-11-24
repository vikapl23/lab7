package com.lab.vibrationanalyzer.presentation.main

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lab.vibrationanalyzer.presentation.analytics.AnalyticsScreen
import com.lab.vibrationanalyzer.presentation.cloud.CloudEvent
import com.lab.vibrationanalyzer.presentation.cloud.CloudScreen
import com.lab.vibrationanalyzer.presentation.common.snackbar.AppSnackbarHost
import com.lab.vibrationanalyzer.presentation.common.snackbar.showError
import com.lab.vibrationanalyzer.presentation.common.snackbar.showInfo
import com.lab.vibrationanalyzer.presentation.control.ControlEvent
import com.lab.vibrationanalyzer.presentation.control.ControlScreen
import com.lab.vibrationanalyzer.presentation.dashboard.DashboardScreen
import com.lab.vibrationanalyzer.presentation.hub.HubScreen
import com.lab.vibrationanalyzer.presentation.main.components.AppTopBar
import com.lab.vibrationanalyzer.presentation.monitor.MonitorScreen
import com.lab.vibrationanalyzer.presentation.rules.RulesScreen
import com.lab.vibrationanalyzer.presentation.settings.SettingsContent
import com.lab.vibrationanalyzer.presentation.settings.SettingsScreen
import com.lab.vibrationanalyzer.presentation.settings.preview.SettingsPreviewData
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/**
 * ЛР7. Головний екран: верхня панель з вкладками, вміст вибраної вкладки і один спільний
 * SnackbarHost для всіх спливаючих повідомлень (інформаційні — темні, помилки — червоні).
 *
 * Тут слухаємо Event, які мають бути видні на БУДЬ-ЯКІЙ вкладці: повідомлення оркестратора,
 * хмари (ЛР3: «Немає інтернету…») і керування (ЛР4: тривога). Решту Event слухає свій Screen.
 */
@Composable
fun MainScreen(mainVm: MainViewModel, vms: ScreenViewModels, modifier: Modifier = Modifier) {
    val state by mainVm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        mainVm.events.collect { event ->
            when (event) {
                is MainEvent.ShowMessage -> snackbar.showInfo(event.text)
                is MainEvent.ShowAlert -> snackbar.showError(event.text)
            }
        }
    }
    LaunchedEffect(Unit) {
        vms.cloud.events.collect { event ->
            when (event) {
                is CloudEvent.ShowMessage -> snackbar.showInfo(event.text)
                is CloudEvent.ShowError -> snackbar.showError(event.text)
            }
        }
    }
    LaunchedEffect(Unit) {
        vms.control.events.collect { event ->
            when (event) {
                is ControlEvent.ShowMessage -> snackbar.showInfo(event.text)
                is ControlEvent.ShowError -> snackbar.showError(event.text)
            }
        }
    }

    MainContent(
        selectedTab = state.selectedTab,
        onAction = mainVm::onAction,
        snackbar = snackbar,
        modifier = modifier
    ) { tab, m ->
        when (tab) {
            AppTab.DASHBOARD -> DashboardScreen(vms.dashboard, vms.control, snackbar, m)
            AppTab.MONITOR -> MonitorScreen(vms.monitor, vms.ai, snackbar, m)
            AppTab.RULES -> RulesScreen(vms.rules, snackbar, m)
            AppTab.CONTROL -> ControlScreen(vms.control, m)
            AppTab.HUB -> HubScreen(vms.hub, snackbar, m)
            AppTab.CLOUD -> CloudScreen(vms.cloud, m)
            AppTab.ANALYTICS -> AnalyticsScreen(vms.analytics, snackbar, m)
            AppTab.SETTINGS -> SettingsScreen(vms.settings, snackbar, m)
        }
    }
}

/** Каркас без ViewModel: верхня панель, Snackbar і слот для вкладки (щоб працював @Preview). */
@Composable
fun MainContent(
    selectedTab: AppTab,
    onAction: (MainAction) -> Unit,
    snackbar: SnackbarHostState,
    modifier: Modifier = Modifier,
    content: @Composable (AppTab, Modifier) -> Unit
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { AppSnackbarHost(snackbar) },
        topBar = { AppTopBar(selectedTab, onSelect = { onAction(MainAction.TabSelected(it)) }) }
    ) { innerPadding ->
        content(selectedTab, Modifier.padding(innerPadding))
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun MainContentPreview() {
    VibrationAnalyzerTheme {
        MainContent(AppTab.SETTINGS, onAction = {}, snackbar = remember { SnackbarHostState() }) { _, m ->
            SettingsContent(SettingsPreviewData.dirty, onAction = {}, modifier = m)
        }
    }
}
