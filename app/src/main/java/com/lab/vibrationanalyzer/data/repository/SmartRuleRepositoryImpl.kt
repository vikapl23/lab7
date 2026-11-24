package com.lab.vibrationanalyzer.data.repository

import kotlinx.coroutines.flow.update

import com.lab.vibrationanalyzer.domain.repository.SmartRuleRepository
import com.lab.vibrationanalyzer.data.local.mapper.toDomain
import com.lab.vibrationanalyzer.data.local.mapper.toEntity

import com.lab.vibrationanalyzer.data.local.dao.SmartRuleDao
import com.lab.vibrationanalyzer.data.local.entity.SmartRuleEntity
import com.lab.vibrationanalyzer.domain.model.RuleAction
import com.lab.vibrationanalyzer.domain.model.RuleMetric
import com.lab.vibrationanalyzer.domain.model.RuleOperator
import com.lab.vibrationanalyzer.domain.model.SmartRule
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * ЛР7. Репозиторій smart-правил: перетворює рядки Room (SmartRuleEntity, де enum — це TEXT)
 * на доменні моделі SmartRule, з якими працює двигун правил і екран «Правила».
 */
class SmartRuleRepositoryImpl(
    private val dao: SmartRuleDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = System::currentTimeMillis
) : SmartRuleRepository {
    /** Усі правила. Рядки з невідомими назвами enum (з майбутньої версії) пропускаємо, а не падаємо. */
    override fun observeRules(): Flow<List<SmartRule>> =
        dao.observeAll().map { list -> list.mapNotNull { it.toDomain() } }.flowOn(ioDispatcher)

    /** Новий (id = 0) — insert, існуючий — update. Повертає id. */
    override suspend fun save(rule: SmartRule): Long = withContext(ioDispatcher) {
        val entity = rule.copy(createdAt = if (rule.createdAt == 0L) clock() else rule.createdAt).toEntity()
        if (rule.id == 0L) dao.insert(entity) else {
            dao.update(entity)
            rule.id
        }
    }

    override suspend fun setEnabled(id: Long, enabled: Boolean) = withContext(ioDispatcher) { dao.setEnabled(id, enabled) }

    override suspend fun delete(id: Long) = withContext(ioDispatcher) { dao.delete(id) }

    /** Перший запуск: створити правила «з коробки». */
    override suspend fun insertDefaults() = withContext(ioDispatcher) {
        dao.insertAll(SmartRule.defaults(clock()).map { it.toEntity() })
    }

    /** Кнопка «Відновити стандартні»: видалити всі правила і створити типові заново. */
    override suspend fun restoreDefaults() = withContext(ioDispatcher) {
        dao.deleteAll()
        dao.insertAll(SmartRule.defaults(clock()).map { it.toEntity() })
    }
}

