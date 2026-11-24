package com.lab.vibrationanalyzer.data.local.prefs

import com.lab.vibrationanalyzer.domain.repository.SettingsStorage

/** Реалізація в пам'яті — для JVM-тестів і Preview. */
class InMemorySettingsStorage : SettingsStorage {
    private val map = HashMap<String, Any>()
    override fun getBoolean(key: String, default: Boolean) = map[key] as? Boolean ?: default
    override fun putBoolean(key: String, value: Boolean) {
        map[key] = value
    }
    override fun getFloat(key: String, default: Float) = map[key] as? Float ?: default
    override fun putFloat(key: String, value: Float) {
        map[key] = value
    }
    override fun getInt(key: String, default: Int) = map[key] as? Int ?: default
    override fun putInt(key: String, value: Int) {
        map[key] = value
    }
    override fun contains(key: String) = key in map
}
