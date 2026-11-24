package com.lab.vibrationanalyzer.domain.repository

import com.lab.vibrationanalyzer.domain.model.SmartRule
import kotlinx.coroutines.flow.Flow

/** ЛР7. Smart-правила користувача (таблиця smart_rules). */
interface SmartRuleRepository {
    fun observeRules(): Flow<List<SmartRule>>
    /** Новий (id = 0) — insert, існуючий — update. Повертає id. */
    suspend fun save(rule: SmartRule): Long
    suspend fun setEnabled(id: Long, enabled: Boolean): Int
    suspend fun delete(id: Long): Int
    /** Перший запуск: створити правила «з коробки». */
    suspend fun insertDefaults(): List<Long>
    /** Видалити всі правила і створити типові заново. */
    suspend fun restoreDefaults(): List<Long>
}
