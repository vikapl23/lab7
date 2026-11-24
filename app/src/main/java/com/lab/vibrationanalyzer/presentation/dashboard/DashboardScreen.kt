package com.lab.vibrationanalyzer.presentation.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lab.vibrationanalyzer.presentation.ai.components.color
import com.lab.vibrationanalyzer.domain.engine.ManualMode
import com.lab.vibrationanalyzer.presentation.control.ControlAction
import com.lab.vibrationanalyzer.presentation.control.ControlState
import com.lab.vibrationanalyzer.presentation.control.ControlViewModel
import com.lab.vibrationanalyzer.domain.device.ble.BleConnectionState
import com.lab.vibrationanalyzer.data.repository.StorageMode
import com.lab.vibrationanalyzer.data.local.entity.StateEvent
import com.lab.vibrationanalyzer.domain.model.EventType
import com.lab.vibrationanalyzer.domain.model.SystemStatus
import com.lab.vibrationanalyzer.presentation.common.components.cloudColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ColorNormal = Color(0xFF2E7D32)
private val ColorWarning = Color(0xFFEF6C00)
private val ColorCritical = Color(0xFFC62828)
private val ColorGrey = Color(0xFF9E9E9E)
private val ColorBlue = Color(0xFF1565C0)

private fun SystemStatus.color(): Color = when (this) {
    SystemStatus.NORMAL -> ColorNormal
    SystemStatus.WARNING -> ColorWarning
    SystemStatus.CRITICAL -> ColorCritical
}

/**
 * ЛР7. Головний екран (Dashboard): уся система на одному екрані в реальному часі.
 * Кнопки вібрації і прожектора викликають ControlViewModel (той самий DecisionEngine, що й на
 * вкладці «Керування»), тому ручна команда з Dashboard має пріоритет «РУЧНЕ», як і там.
 */
@Composable
fun DashboardScreen(vm: DashboardViewModel, controlVm: ControlViewModel, modifier: Modifier = Modifier) {
    val state by vm.state.collectAsStateWithLifecycle()
    val control by controlVm.state.collectAsStateWithLifecycle()
    DashboardContent(state, control, vm::onAction, controlVm::onAction, modifier)
}

// Чиста функція: State на вході, Action на виході.
@Composable
fun DashboardContent(
    state: DashboardState,
    control: ControlState,
    onAction: (DashboardAction) -> Unit,
    onControl: (ControlAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Smart Vibration System", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Варіант 15 · аналізатор вібрації та антизлам", style = MaterialTheme.typography.bodySmall)
        StatusWidget(state)
        QuickControlsCard(state, control, onAction, onControl)
        ConnectionsCard(state, onAction)
        LastEventsCard(state)
        ReliabilityCard(state, onAction)
    }
}

/** Віджет поточного стану: загальний статус + прогноз моделі ШІ + активні правила. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatusWidget(state: DashboardState) {
    val color = state.status.color()
    Card(colors = CardDefaults.cardColors(containerColor = color), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "${state.status.emoji} Стан системи: ${state.status.title}",
                color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold
            )
            Text(state.status.description, color = Color.White, style = MaterialTheme.typography.bodyMedium)
            HorizontalDivider(color = Color.White.copy(alpha = 0.4f), modifier = Modifier.padding(vertical = 4.dp))
            Text(
                "RMS %.2f м/с² · за порогами: %s".format(state.rms, state.vibrationState?.title ?: "—"),
                color = Color.White, fontFamily = FontFamily.Monospace
            )
            val ai = state.aiClass
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🤖 ШІ (TFLite): ", color = Color.White)
                if (ai == null) {
                    Text("накопичення даних / вимкнено", color = Color.White)
                } else {
                    Box(
                        Modifier
                            .background(Color.White, CircleShape)
                            .padding(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Text(
                            "${ai.emoji} ${ai.title} ${Math.round(state.aiConfidence * 100)}%",
                            color = ai.color(), fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            if (state.activeRules.isNotEmpty()) {
                Text("Активні правила:", color = Color.White, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.activeRules.forEach { name ->
                        Box(
                            Modifier
                                .background(Color.White.copy(alpha = 0.25f), CircleShape)
                                .padding(horizontal = 10.dp, vertical = 2.dp)
                        ) { Text("⚡ $name", color = Color.White, style = MaterialTheme.typography.labelMedium) }
                    }
                }
            }
            if (state.criticalCount > 0) {
                Text("Критичних подій за сеанс: ${state.criticalCount}", color = Color.White, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** Кнопки швидкого керування актуаторами (телефон) і смарт-хабом (BLE). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickControlsCard(
    state: DashboardState,
    control: ControlState,
    onAction: (DashboardAction) -> Unit,
    onControl: (ControlAction) -> Unit
) {
    val decision = control.decision
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("🎛️ Швидке керування актуаторами", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Indicator("Сирена", decision?.alarmActive == true, decision?.alarmSource?.title)
                Indicator("Прожектор", control.torchOn, decision?.torchSource?.title)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FilledTonalButton(onClick = { onControl(ControlAction.TestVibrationClick) }) { Text("📳 Тест сирени") }
                FilterChip(
                    selected = control.manualAlarm == ManualMode.OFF,
                    onClick = {
                        onControl(
                            ControlAction.ManualAlarmChanged(
                                if (control.manualAlarm == ManualMode.OFF) ManualMode.AUTO else ManualMode.OFF
                            )
                        )
                    },
                    label = { Text(if (control.manualAlarm == ManualMode.OFF) "🔕 Тиша (натисніть → Авто)" else "🔕 Тиша") }
                )
            }
            Text("Прожектор:", style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ManualMode.entries.forEach { mode ->
                    FilterChip(
                        selected = control.manualTorch == mode,
                        onClick = { onControl(ControlAction.ManualTorchChanged(mode)) },
                        label = { Text(mode.title) }
                    )
                }
            }
            HorizontalDivider()
            Text("Смарт-хаб VibroHub-15 (BLE):", style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedButton(onClick = { onAction(DashboardAction.RelayOffClick) }) { Text("⛔ Реле OFF") }
                OutlinedButton(onClick = { onAction(DashboardAction.RelayOnClick) }) { Text("▶️ Реле ON") }
                OutlinedButton(onClick = { onAction(DashboardAction.HubAlarmOffClick) }) { Text("🔇 Сирена хаба OFF") }
            }
            state.lastBleCommand?.let {
                Text("Остання команда на хаб: $it", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

@Composable
private fun Indicator(label: String, on: Boolean, source: String?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(14.dp)
                .background(if (on) ColorCritical else ColorGrey, CircleShape)
        )
        Spacer(Modifier.width(6.dp))
        Column {
            Text("$label: ${if (on) "УВІМК" else "вимк"}", fontWeight = FontWeight.SemiBold)
            if (on && source != null) Text(source, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Статус хмарного з'єднання і Bluetooth-мока. */
@Composable
private fun ConnectionsCard(state: DashboardState, onAction: (DashboardAction) -> Unit) {
    val outbox = state.outbox
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("🔗 З'єднання", fontWeight = FontWeight.SemiBold)

            StatusRow(
                color = if (state.online) ColorNormal else ColorCritical,
                title = if (state.online) "Інтернет: є" else "Інтернет: НЕМАЄ (дані накопичуються в БД)"
            )
            StatusRow(color = cloudColor(state.cloudOk), title = "Телеметрія (ЛР3): ${state.cloudStatus.title}")
            val outboxColor = when {
                outbox.lastError != null -> ColorCritical
                outbox.pending > 0 -> ColorWarning
                outbox.lastSyncAtMs != null -> ColorNormal
                else -> ColorGrey
            }
            StatusRow(
                color = outboxColor,
                title = "Журнал подій → хмара: ${if (outbox.syncing) "відправка…" else "у черзі ${outbox.pending}"}"
            )
            Text(
                "Відправлено: ${outbox.sentTotal} · остання синхронізація: ${outbox.lastSyncAtMs?.let(::time) ?: "—"}" +
                    (outbox.lastError?.let { "\nПомилка: $it" } ?: "") +
                    (outbox.nextRetryInMs?.let { " · повтор через ${it / 1000} с" } ?: ""),
                style = MaterialTheme.typography.bodySmall
            )
            Text(outbox.backendName, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
            OutlinedButton(onClick = { onAction(DashboardAction.SyncNowClick) }) { Text("☁️ Синхронізувати зараз") }

            HorizontalDivider()
            val bleColor = when {
                state.bleConnection.isConnected -> ColorNormal
                state.bleConnection == BleConnectionState.DISCONNECTED -> ColorCritical
                else -> ColorWarning
            }
            StatusRow(color = bleColor, title = "Bluetooth-мок: ${state.bleConnection.label}")
            state.hubStatus?.let { hub ->
                Text(
                    "Хаб: реле ${if (hub.relayOn) "ON (двигун працює)" else "OFF (двигун зупинено)"} · " +
                        "сирена ${if (hub.alarmOn) "ON" else "OFF"} · батарея ${hub.batteryPercent}%",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (state.bleConnection == BleConnectionState.DISCONNECTED) {
                OutlinedButton(onClick = { onAction(DashboardAction.ConnectHubClick) }) { Text("📡 Підключити VibroHub-15") }
            }
        }
    }
}

@Composable
private fun StatusRow(color: Color, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(12.dp)
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(8.dp))
        Text(title, color = color, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

/** Останні 5 записів таблиці state_events (оновлюються самі: Flow з Room). */
@Composable
private fun LastEventsCard(state: DashboardState) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("🗄️ Останні записи БД (усього ${state.totalEvents})", fontWeight = FontWeight.SemiBold)
            if (state.lastEvents.isEmpty()) Text("Поки що подій немає")
            state.lastEvents.forEach { EventRow(it) }
            Text("☁️✓ — уже у Firebase, ⏳ — чекає в черзі на відправку", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun EventRow(e: StateEvent) {
    val type = EventType.parse(e.type)
    val color = when (type) {
        EventType.CRITICAL -> ColorCritical
        EventType.RULE -> ColorWarning
        EventType.BLE -> ColorBlue
        EventType.RECOVERED -> ColorNormal
        else -> MaterialTheme.colorScheme.onSurface
    }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${time(e.timestamp)}  ${type.title}",
                color = color, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(if (e.synced) "☁️✓" else "⏳")
        }
        Text(e.message, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** Надійність: фільтр шуму, автозахист, пам'ять. */
@Composable
private fun ReliabilityCard(state: DashboardState, onAction: (DashboardAction) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("🛡️ Надійність", fontWeight = FontWeight.SemiBold)
            SwitchRow("Фільтр шуму (проти хибних спрацювань)", state.noiseFilter) {
                onAction(DashboardAction.NoiseFilterToggled(it))
            }
            SwitchRow("Автозахист: критичний стан → RELAY:OFF + ALARM:ON на хаб", state.bleAutoProtect) {
                onAction(DashboardAction.AutoProtectToggled(it))
            }
            val info = state.storageInfo
            Text(
                "Вільна пам'ять: ${if (info.freeMb >= 0) "${info.freeMb} МБ" else "—"} · файл БД: ${info.databaseKb} КБ",
                style = MaterialTheme.typography.bodySmall
            )
            val s = state.storage
            val warn = s.mode != StorageMode.OK || info.low
            Text(
                "Сховище: ${s.mode.title}" +
                    (if (s.inMemory > 0) " · у RAM ${s.inMemory} подій" else "") +
                    (if (info.low) " · МАЛО МІСЦЯ, увімкнено прибирання" else ""),
                color = if (warn) ColorCritical else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (warn) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun SwitchRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private fun time(ms: Long): String = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(ms))
