package com.lab.vibrationanalyzer.data.local.db

import com.lab.vibrationanalyzer.data.local.dao.SensorRecordDao
import com.lab.vibrationanalyzer.data.local.dao.SmartRuleDao
import com.lab.vibrationanalyzer.data.local.dao.StateEventDao
import com.lab.vibrationanalyzer.data.local.entity.SensorRecordEntity
import com.lab.vibrationanalyzer.data.local.entity.SmartRuleEntity
import com.lab.vibrationanalyzer.data.local.entity.StateEventEntity

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * ЛР5. Database — точка входу в локальну БД `smart_vibration.db`.
 *
 * @Database перелічує всі таблиці (entities) і версію схеми.
 *
 * ЛР7: версія 2 — додано таблиці `state_events` (журнал подій + черга на відправку в хмару)
 * і `smart_rules` (правила користувача). Щоб при оновленні додатка НЕ втратити історію
 * графіка з ЛР5, описано міграцію [MIGRATION_1_2]: вона лише створює нові таблиці.
 *
 * Синглтон: відкриття SQLite-файлу — дорога операція, а два відкриті з'єднання
 * до одного файлу можуть конфліктувати. Тому на весь процес існує рівно один
 * екземпляр, який повертає [getInstance].
 */
@Database(
    entities = [SensorRecordEntity::class, StateEventEntity::class, SmartRuleEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    /** Реалізацію цих методів генерує Room (AppDatabase_Impl). */
    abstract fun sensorRecordDao(): SensorRecordDao
    abstract fun stateEventDao(): StateEventDao       // ЛР7
    abstract fun smartRuleDao(): SmartRuleDao         // ЛР7

    companion object {
        const val DATABASE_NAME = "smart_vibration.db"

        /**
         * ЛР7. Міграція 1 → 2. SQL має ТОЧНО відповідати тому, що Room очікує за класами @Entity
         * (назви, типи, NOT NULL, індекси), інакше при відкритті БД Room кине
         * IllegalStateException «Migration didn't properly handle…».
         * Kotlin Long/Int/Boolean → INTEGER, Float → REAL, String → TEXT; nullable — без NOT NULL.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `state_events` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`timestamp` INTEGER NOT NULL, " +
                        "`type` TEXT NOT NULL, " +
                        "`status` TEXT NOT NULL, " +
                        "`rms` REAL NOT NULL, " +
                        "`aiClass` TEXT, " +
                        "`aiConfidence` REAL, " +
                        "`actuatorOn` INTEGER NOT NULL, " +
                        "`message` TEXT NOT NULL, " +
                        "`synced` INTEGER NOT NULL, " +
                        "`syncAttempts` INTEGER NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_state_events_synced` ON `state_events` (`synced`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_state_events_timestamp` ON `state_events` (`timestamp`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `smart_rules` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`metric` TEXT NOT NULL, " +
                        "`operator` TEXT NOT NULL, " +
                        "`threshold` REAL NOT NULL, " +
                        "`action` TEXT NOT NULL, " +
                        "`holdMs` INTEGER NOT NULL, " +
                        "`cooldownMs` INTEGER NOT NULL, " +
                        "`enabled` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
            }
        }

        // @Volatile — зміна поля одразу видна всім потокам (без кешування в регістрах CPU)
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Потокобезпечний синглтон (double-checked locking):
         * 1) швидка перевірка без блокування — у 99,9 % викликів БД уже створена;
         * 2) якщо ні — заходимо в synchronized і перевіряємо ще раз, бо інший потік
         *    міг створити БД, поки ми чекали на блокування.
         */
        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,   // НЕ Activity: інакше витік пам'яті
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2)   // ЛР7: зберігаємо дані ЛР5 при оновленні
                    // Якщо міграції для якоїсь версії немає — перестворюємо таблиці (навчальний проєкт)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
