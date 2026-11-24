package com.lab.vibrationanalyzer.helpers

import android.content.Context
import com.lab.vibrationanalyzer.system.ISettingsStorage

/** ЛР7. Налаштування в SharedPreferences (файл shared_prefs/smart_system.xml). */
class SharedPrefsSettingsStorage(context: Context) : ISettingsStorage {
    private val prefs = context.applicationContext.getSharedPreferences("smart_system", Context.MODE_PRIVATE)
    override fun getBoolean(key: String, default: Boolean) = prefs.getBoolean(key, default)
    override fun putBoolean(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }
}
