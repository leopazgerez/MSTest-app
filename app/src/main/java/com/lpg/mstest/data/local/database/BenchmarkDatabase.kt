package com.lpg.mstest.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.lpg.mstest.data.local.dao.BenchmarkResultDao
import com.lpg.mstest.data.local.entity.BenchmarkResultEntity

@Database(
    entities = [BenchmarkResultEntity::class],
    version = 1,
    exportSchema = false
)
abstract class BenchmarkDatabase : RoomDatabase() {
    abstract fun benchmarkResultDao(): BenchmarkResultDao

    companion object {
        const val DATABASE_NAME = "benchmark_database"
    }
}
