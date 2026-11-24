package com.lab.vibrationanalyzer.testutil

import com.lab.vibrationanalyzer.domain.device.INetworkMonitor
import com.lab.vibrationanalyzer.domain.device.ISmartActuator
import com.lab.vibrationanalyzer.domain.engine.SyncPolicy
import com.lab.vibrationanalyzer.domain.model.AlarmThresholds
import com.lab.vibrationanalyzer.domain.model.CloudSyncState
import com.lab.vibrationanalyzer.domain.model.OfferResult
import com.lab.vibrationanalyzer.domain.model.SensorData
import com.lab.vibrationanalyzer.domain.model.SmartRule
import com.lab.vibrationanalyzer.domain.model.VibrationReading
import com.lab.vibrationanalyzer.domain.model.VibrationState
import com.lab.vibrationanalyzer.domain.repository.CloudRepository
import com.lab.vibrationanalyzer.domain.repository.SmartRuleRepository
import com.lab.vibrationanalyzer.domain.repository.ThresholdsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Пороги в пам'яті; [failNext] — імітація технічної помилки сховища. */
class FakeThresholdsRepository(initial: AlarmThresholds = AlarmThresholds.DEFAULT) : ThresholdsRepository {
    override val thresholds = MutableStateFlow(initial)
    var failNext: Throwable? = null
    var saves = 0

    override suspend fun save(thresholds: AlarmThresholds) {
        failNext?.let { failNext = null; throw it }
        saves++
        this.thresholds.value = thresholds
    }

    override suspend fun reset() {
        failNext?.let { failNext = null; throw it }
        thresholds.value = AlarmThresholds.DEFAULT
    }
}

/** Таблиця правил у пам'яті. */
class FakeSmartRuleRepository(initial: List<SmartRule> = emptyList()) : SmartRuleRepository {
    val rules = MutableStateFlow(initial)
    var failNext: Throwable? = null
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0) + 1

    private fun maybeFail() { failNext?.let { failNext = null; throw it } }

    override fun observeRules(): Flow<List<SmartRule>> = rules

    override suspend fun save(rule: SmartRule): Long {
        maybeFail()
        return if (rule.id == 0L) {
            val id = nextId++
            rules.value = rules.value + rule.copy(id = id)
            id
        } else {
            rules.value = rules.value.map { if (it.id == rule.id) rule else it }
            rule.id
        }
    }

    override suspend fun setEnabled(id: Long, enabled: Boolean): Int {
        maybeFail()
        rules.value = rules.value.map { if (it.id == id) it.copy(enabled = enabled) else it }
        return 1
    }

    override suspend fun delete(id: Long): Int {
        maybeFail()
        val before = rules.value.size
        rules.value = rules.value.filterNot { it.id == id }
        return before - rules.value.size
    }

    override suspend fun insertDefaults(): List<Long> = SmartRule.defaults(0).map { save(it) }

    override suspend fun restoreDefaults(): List<Long> {
        maybeFail()
        rules.value = emptyList()
        return insertDefaults()
    }
}

class FakeNetworkMonitor(online: Boolean = true) : INetworkMonitor {
    override val isOnline = MutableStateFlow(online)
}

/** Хмара, що повертає заданий результат offer. */
class FakeCloudRepository(
    override val deviceId: String = "vibro-test",
    override val usingMockApi: Boolean = false
) : CloudRepository {
    override val state = MutableStateFlow(CloudSyncState(backendName = "fake"))
    override val policy = SyncPolicy(intervalMs = 5_000, delta = 1f)
    var nextOffer: OfferResult = OfferResult.Skipped
    var flushResult: Result<Int> = Result.success(0)
    val offered = mutableListOf<SensorData>()
    var networkLostCalls = 0
    var flushCalls = 0

    override suspend fun offer(data: SensorData): OfferResult {
        offered += data
        return nextOffer
    }

    override suspend fun flushPending(): Int {
        flushCalls++
        return flushResult.getOrThrow()
    }

    override fun onNetworkLost() { networkLostCalls++ }
}

class FakeActuator(
    override val hasFlash: Boolean = true,
    override val hasVibrator: Boolean = true
) : ISmartActuator {
    override val torchOn = MutableStateFlow(false)
    var alarms = 0
    var stops = 0
    var released = false
    var failTorch: RuntimeException? = null

    override fun triggerAlarm() { alarms++ }
    override fun stopAlarm() { stops++ }
    override fun toggleFlashlight(status: Boolean): Boolean {
        failTorch?.let { throw it }
        torchOn.value = status
        return true
    }
    override fun release() { released = true }
}

/** Відлік сенсора для тестів. */
fun reading(
    rms: Float,
    state: VibrationState = VibrationState.fromRms(rms),
    timestampMs: Long = 1_000L,
    x: Float = 0.1f
) = VibrationReading(
    rms = rms, peak = rms, state = state, wearPercent = 5f, timestampMs = timestampMs,
    x = x, y = 9.81f, z = 0.2f, fx = x, fy = 9.81f, fz = 0.2f, magnitude = 9.81f
)

