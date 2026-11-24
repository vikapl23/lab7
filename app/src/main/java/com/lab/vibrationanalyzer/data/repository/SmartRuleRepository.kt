package com.lab.vibrationanalyzer.data.repository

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
class SmartRuleRepository(
    private val dao: SmartRuleDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = System::currentTimeMillis
) {
    /** Усі правила. Рядки з невідомими назвами enum (з майбутньої версії) пропускаємо, а не падаємо. */
    fun observeRules(): Flow<List<SmartRule>> =
        dao.observeAll().map { list -> list.mapNotNull { it.toDomain() } }.flowOn(ioDispatcher)

    /** Новий (id = 0) — insert, існуючий — update. Повертає id. */
    suspend fun save(rule: SmartRule): Long = withContext(ioDispatcher) {
        val entity = rule.copy(createdAt = if (rule.createdAt == 0L) clock() else rule.createdAt).toEntity()
        if (rule.id == 0L) dao.insert(entity) else {
            dao.update(entity)
            rule.id
        }
    }

    suspend fun setEnabled(id: Long, enabled: Boolean) = withContext(ioDispatcher) { dao.setEnabled(id, enabled) }

    suspend fun delete(id: Long) = withContext(ioDispatcher) { dao.delete(id) }

    /** Перший запуск: створити правила «з коробки». */
    suspend fun insertDefaults() = withContext(ioDispatcher) {
        dao.insertAll(SmartRule.defaults(clock()).map { it.toEntity() })
    }

    /** Кнопка «Відновити стандартні»: видалити всі правила і створити типові заново. */
    suspend fun restoreDefaults() = withContext(ioDispatcher) {
        dao.deleteAll()
        dao.insertAll(SmartRule.defaults(clock()).map { it.toEntity() })
    }
}

fun SmartRule.toEntity() = SmartRuleEntity(
    id = id,
    name = name,
    metric = metric.name,
    operator = operator.name,
    threshold = threshold,
    action = action.name,
    holdMs = holdMs,
    cooldownMs = cooldownMs,
    enabled = enabled,
    createdAt = createdAt
)

fun SmartRuleEntity.toDomain(): SmartRule? {
    val m = RuleMetric.entries.firstOrNull { it.name == metric } ?: return null
    val op = RuleOperator.entries.firstOrNull { it.name == operator } ?: return null
    val a = RuleAction.entries.firstOrNull { it.name == action } ?: return null
    return SmartRule(id, name, m, op, threshold, a, holdMs, cooldownMs, enabled, createdAt)
}
