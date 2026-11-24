package com.lab.vibrationanalyzer.data.device.system

import com.lab.vibrationanalyzer.domain.device.IStorageMonitor

import android.content.Context
import android.os.StatFs
import com.lab.vibrationanalyzer.data.local.db.AppDatabase

/** ЛР7. Реалізація на StatFs (Android API): вільне місце в /data/data/<пакет>/databases. */
class StorageMonitor(private val context: Context) : IStorageMonitor {

    override fun freeBytes(): Long = runCatching {
        val dir = context.getDatabasePath(AppDatabase.DATABASE_NAME).parentFile ?: context.filesDir
        StatFs(dir.absolutePath).availableBytes
    }.getOrDefault(Long.MAX_VALUE)

    override fun databaseBytes(): Long {
        val db = context.getDatabasePath(AppDatabase.DATABASE_NAME)
        return listOf(db.path, "${db.path}-wal", "${db.path}-shm")
            .sumOf { path -> java.io.File(path).takeIf { it.exists() }?.length() ?: 0L }
    }
}
