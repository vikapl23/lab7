package com.lab.vibrationanalyzer.data.local.dao

import com.lab.vibrationanalyzer.data.local.entity.SmartRuleEntity

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** ЛР7. DAO таблиці `smart_rules`. */
@Dao
interface SmartRuleDao {

    /** Усі правила; Flow оновлюється після кожної зміни → двигун правил одразу бачить нові. */
    @Query("SELECT * FROM smart_rules ORDER BY createdAt ASC, id ASC")
    fun observeAll(): Flow<List<SmartRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: SmartRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rules: List<SmartRuleEntity>): List<Long>

    @Update
    suspend fun update(rule: SmartRuleEntity): Int

    @Query("UPDATE smart_rules SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean): Int

    @Query("DELETE FROM smart_rules WHERE id = :id")
    suspend fun delete(id: Long): Int

    @Query("DELETE FROM smart_rules")
    suspend fun deleteAll(): Int
}
