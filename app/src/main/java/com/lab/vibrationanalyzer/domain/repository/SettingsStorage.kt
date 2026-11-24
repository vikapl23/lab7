package com.lab.vibrationanalyzer.domain.repository

/** ЛР7. Де зберігати налаштування. У додатку — SharedPreferences, у тестах — звичайна Map. */
interface SettingsStorage {
    fun getBoolean(key: String, default: Boolean): Boolean
    fun putBoolean(key: String, value: Boolean)
    fun getFloat(key: String, default: Float): Float
    fun putFloat(key: String, value: Float)
    fun getInt(key: String, default: Int): Int
    fun putInt(key: String, value: Int)
    fun contains(key: String): Boolean
}
