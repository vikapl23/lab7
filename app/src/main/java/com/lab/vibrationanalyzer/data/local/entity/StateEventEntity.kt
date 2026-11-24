package com.lab.vibrationanalyzer.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * ЛР7. Entity — одна подія журналу смарт-системи (таблиця `state_events`).
 *
 * Це водночас і «чорна скринька» системи, і черга на відправку в хмару (патерн Outbox):
 * подія спершу ЗАВЖДИ пишеться в локальну БД з synced = 0, а EventSyncManager потім
 * відправляє несинхронізовані події у Firebase і ставить synced = 1.
 * Тому, якщо інтернету немає, події не губляться — вони накопичуються в БД.
 *
 * ```
 * CREATE TABLE state_events (
 *   id            INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
 *   timestamp     INTEGER NOT NULL,   -- мс від 01.01.1970
 *   type          TEXT    NOT NULL,   -- EventType: CRITICAL, RULE, HEARTBEAT…
 *   status        TEXT    NOT NULL,   -- SystemStatus: NORMAL / WARNING / CRITICAL
 *   rms           REAL    NOT NULL,   -- RMS вібрації в цей момент, м/с²
 *   aiClass       TEXT,               -- клас моделі ШІ (calm/touch/machine/tamper) або NULL
 *   aiConfidence  REAL,               -- ймовірність класу 0..1 або NULL
 *   actuatorOn    INTEGER NOT NULL,   -- 1, якщо працював актуатор
 *   message       TEXT    NOT NULL,   -- опис для людини
 *   synced        INTEGER NOT NULL,   -- 0 — ще не в хмарі, 1 — відправлено
 *   syncAttempts  INTEGER NOT NULL    -- скільки разів відправка не вдалася
 * )
 * ```
 * Індекс по synced пришвидшує вибірку черги «WHERE synced = 0», по timestamp — «останні N».
 */
@Entity(
    tableName = StateEventEntity.TABLE,
    indices = [Index(value = ["synced"]), Index(value = ["timestamp"])]
)
data class StateEventEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "timestamp")
    val timestamp: Long,

    @ColumnInfo(name = "type")
    val type: String,

    @ColumnInfo(name = "status")
    val status: String,

    @ColumnInfo(name = "rms")
    val rms: Float,

    @ColumnInfo(name = "aiClass")
    val aiClass: String? = null,

    @ColumnInfo(name = "aiConfidence")
    val aiConfidence: Float? = null,

    @ColumnInfo(name = "actuatorOn")
    val actuatorOn: Boolean = false,

    @ColumnInfo(name = "message")
    val message: String,

    @ColumnInfo(name = "synced")
    val synced: Boolean = false,

    @ColumnInfo(name = "syncAttempts")
    val syncAttempts: Int = 0
) {
    companion object {
        const val TABLE = "state_events"
    }
}
