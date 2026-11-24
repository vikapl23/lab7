package com.lab.vibrationanalyzer.presentation.hub

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lab.vibrationanalyzer.domain.device.ble.BleConnectionState
import com.lab.vibrationanalyzer.presentation.common.components.ScreenColumn
import com.lab.vibrationanalyzer.presentation.common.components.ScreenHeader
import com.lab.vibrationanalyzer.presentation.common.snackbar.showError
import com.lab.vibrationanalyzer.presentation.common.snackbar.showInfo
import com.lab.vibrationanalyzer.presentation.hub.components.ConnectionStatusCard
import com.lab.vibrationanalyzer.presentation.hub.components.HubControlCard
import com.lab.vibrationanalyzer.presentation.hub.components.ScanCard
import com.lab.vibrationanalyzer.presentation.hub.components.TerminalCard
import com.lab.vibrationanalyzer.presentation.hub.preview.HubPreviewData
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Дозволи Bluetooth, які на Android 12+ запитуються під час роботи. */
private val BLE_PERMISSIONS = arrayOf(
    Manifest.permission.BLUETOOTH_SCAN,
    Manifest.permission.BLUETOOTH_CONNECT
)

@Composable
fun HubScreen(vm: HubViewModel, snackbar: SnackbarHostState, modifier: Modifier = Modifier) {
    val state by vm.state.collectAsStateWithLifecycle()

    // Результат системного діалогу дозволів повертаємо у ViewModel як Action
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        vm.onAction(HubAction.PermissionsResult(granted = result.values.all { it }))
    }

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                HubEvent.RequestBlePermissions -> permissionLauncher.launch(BLE_PERMISSIONS)
                is HubEvent.ShowMessage -> snackbar.showInfo(event.text)
                is HubEvent.ShowError -> snackbar.showError(event.text)
            }
        }
    }

    HubContent(state = state, onAction = vm::onAction, modifier = modifier)
}

// Чиста функція: State на вході, Action на виході.
@Composable
fun HubContent(state: HubState, onAction: (HubAction) -> Unit, modifier: Modifier = Modifier) {
    ScreenColumn(modifier) {
        ScreenHeader("Смарт-хаб (BLE)", subtitle = "VibroHub-15: реле двигуна і сирена")
        ConnectionStatusCard(state, onAction)
        ScanCard(state, onAction)
        if (state.connectedDevice != null && state.connection != BleConnectionState.CONNECTING) {
            HubControlCard(state, onAction)
        }
        TerminalCard(state.terminal, onClear = { onAction(HubAction.ClearTerminalClick) })
    }
}

@Preview(showBackground = true, heightDp = 1800)
@Composable
private fun HubContentConnectedPreview() {
    VibrationAnalyzerTheme { HubContent(HubPreviewData.connected, onAction = {}) }
}

@Preview(showBackground = true, heightDp = 1200)
@Composable
private fun HubContentDisconnectedPreview() {
    VibrationAnalyzerTheme { HubContent(HubPreviewData.disconnected, onAction = {}) }
}
