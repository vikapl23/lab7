package com.lab.vibrationanalyzer.domain.settings

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** ЛР7. Де зберігати налаштування. У додатку — SharedPreferences, у тестах — звичайна Map. */
interface ISettingsStorage {
    fun getBoolean(key: String, default: Boolean): Boolean
    fun putBoolean(key: String, value: Boolean)
}

/** Реалізація в пам'яті — для JVM-тестів. */
class InMemorySettingsStorage : ISettingsStorage {
    private val map = HashMap<String, Boolean>()
    override fun getBoolean(key: String, default: Boolean) = map[key] ?: default
    override fun putBoolean(key: String, value: Boolean) {
        map[key] = value
    }
}

/**
 * ЛР7. Налаштування системи, які користувач змінює на Dashboard / Моніторі / Смарт-хабі.
 * Кожне — StateFlow (екрани і оркестратор реагують на зміну одразу) + запис у сховище
 * (переживає перезапуск додатка).
 */
class SystemSettings(private val storage: ISettingsStorage) {

    private val _noiseFilter = MutableStateFlow(storage.getBoolean(KEY_NOISE_FILTER, true))
    /** Медіанний фільтр шуму перед аналізатором (захист від хибних спрацювань). */
    val noiseFilter: StateFlow<Boolean> = _noiseFilter.asStateFlow()

    private val _bleAutoProtect = MutableStateFlow(storage.getBoolean(KEY_BLE_AUTO_PROTECT, true))
    /** Критичний стан → команда RELAY:OFF і ALARM:ON на смарт-хаб. */
    val bleAutoProtect: StateFlow<Boolean> = _bleAutoProtect.asStateFlow()

    private val _bleAutoConnect = MutableStateFlow(storage.getBoolean(KEY_BLE_AUTO_CONNECT, true))
    /** Автоматично підключатися до VibroHub-15 при старті (щоб команда пішла без участі людини). */
    val bleAutoConnect: StateFlow<Boolean> = _bleAutoConnect.asStateFlow()

    fun setNoiseFilter(enabled: Boolean) = set(_noiseFilter, KEY_NOISE_FILTER, enabled)
    fun setBleAutoProtect(enabled: Boolean) = set(_bleAutoProtect, KEY_BLE_AUTO_PROTECT, enabled)
    fun setBleAutoConnect(enabled: Boolean) = set(_bleAutoConnect, KEY_BLE_AUTO_CONNECT, enabled)

    /** Чи вже створено стандартні правила (щоб не створювати їх знову, якщо користувач їх видалив). */
    var defaultRulesSeeded: Boolean
        get() = storage.getBoolean(KEY_RULES_SEEDED, false)
        set(value) = storage.putBoolean(KEY_RULES_SEEDED, value)

    private fun set(flow: MutableStateFlow<Boolean>, key: String, value: Boolean) {
        flow.value = value
        storage.putBoolean(key, value)
    }

    private companion object {
        const val KEY_NOISE_FILTER = "noise_filter"
        const val KEY_BLE_AUTO_PROTECT = "ble_auto_protect"
        const val KEY_BLE_AUTO_CONNECT = "ble_auto_connect"
        const val KEY_RULES_SEEDED = "default_rules_seeded"
    }
}
