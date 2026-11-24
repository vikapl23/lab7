package com.lab.vibrationanalyzer.data.local.prefs

import android.content.Context
import com.lab.vibrationanalyzer.core.logging.AppLog
import com.lab.vibrationanalyzer.domain.repository.SettingsStorage

/**
 * ЛР7. Налаштування в SharedPreferences (файл shared_prefs/smart_system.xml).
 *
 * Robustness: якщо у файлі під ключем лежить значення іншого типу (стара версія додатка,
 * ручне редагування), SharedPreferences кидає ClassCastException. Ми не падаємо, а
 * повертаємо значення за замовчуванням і пишемо помилку в Logcat.
 */
class SharedPrefsSettingsStorage(context: Context) : SettingsStorage {
    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    override fun getBoolean(key: String, default: Boolean) = safe(key, default) { prefs.getBoolean(key, default) }
    override fun putBoolean(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    override fun getFloat(key: String, default: Float) = safe(key, default) { prefs.getFloat(key, default) }
    override fun putFloat(key: String, value: Float) {
        prefs.edit().putFloat(key, value).apply()
    }

    override fun getInt(key: String, default: Int) = safe(key, default) { prefs.getInt(key, default) }
    override fun putInt(key: String, value: Int) {
        prefs.edit().putInt(key, value).apply()
    }

    override fun contains(key: String): Boolean = prefs.contains(key)

    private inline fun <T> safe(key: String, default: T, read: () -> T): T = try {
        read()
    } catch (e: ClassCastException) {
        AppLog.e(TAG, "налаштування '$key' має неочікуваний тип → значення за замовчуванням", e)
        default
    }

    private companion object {
        const val FILE = "smart_system"
        const val TAG = "SETTINGS"
    }
}
