package com.lab.vibrationanalyzer.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * ЛР7. Entity — одне smart-правило користувача (таблиця `smart_rules`).
 * Правила зберігаються в БД, тому переживають перезапуск додатка.
 *
 * Перелічувані поля (metric, operator, action) зберігаємо як TEXT з назвою enum
 * (наприклад "AXIS_X", "GT", "VIBRATE"): так у DB Inspector їх легко читати, а якщо
 * в новій версії з'явиться невідома назва, SmartRuleRepository просто пропустить рядок.
 */
@Entity(tableName = SmartRuleEntity.TABLE)
data class SmartRuleEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "metric")
    val metric: String,

    @ColumnInfo(name = "operator")
    val operator: String,

    @ColumnInfo(name = "threshold")
    val threshold: Float,

    @ColumnInfo(name = "action")
    val action: String,

    @ColumnInfo(name = "holdMs")
    val holdMs: Long,

    @ColumnInfo(name = "cooldownMs")
    val cooldownMs: Long,

    @ColumnInfo(name = "enabled")
    val enabled: Boolean,

    @ColumnInfo(name = "createdAt")
    val createdAt: Long
) {
    companion object {
        const val TABLE = "smart_rules"
    }
}
