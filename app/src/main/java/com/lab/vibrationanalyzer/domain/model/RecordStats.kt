package com.lab.vibrationanalyzer.domain.model

import com.lab.vibrationanalyzer.domain.model.SensorRecord
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Результат агрегатного запиту [SensorRecordDao.observeStats].
 * Це НЕ таблиця (немає @Entity) — Room просто розкладає колонки SELECT у поля за назвами.
 * AVG, MAX і SUM повертають NULL, коли рядків немає, тому ці поля nullable.
 * (Значень за замовчуванням навмисно немає: тоді в класу один конструктор і Room не вагається.)
 */
data class RecordStats(
    val count: Int,
    val average: Float?,
    val maximum: Float?,
    val triggeredCount: Int?
) {
    companion object {
        val EMPTY = RecordStats(count = 0, average = null, maximum = null, triggeredCount = null)
    }
}
