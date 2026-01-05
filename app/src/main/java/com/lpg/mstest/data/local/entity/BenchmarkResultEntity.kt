package com.lpg.mstest.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "benchmark_results")
data class BenchmarkResultEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestamp: Long,
    val storageType: String,
    val bufferSizeBytes: Int,
    val fileSizeMB: Int,
    val iterations: Int,
    val sequentialReadSpeed: Double,
    val sequentialWriteSpeed: Double,
    val randomRead4KSpeed: Double,
    val randomWrite4KSpeed: Double,
    val deviceModel: String,
    val deviceManufacturer: String,
    val androidVersion: String,
    val totalInternalStorageGB: Double,
    val availableInternalStorageGB: Double,
    val totalExternalStorageGB: Double?,
    val availableExternalStorageGB: Double?,
    // Campos adicionales para ExternalStorageInfo
    val externalStorageId: String? = null,
    val externalStorageName: String? = null,
    val externalStoragePath: String? = null,
    val externalStorageIsRemovable: Boolean? = null,
    val externalStorageIsPrimary: Boolean? = null
)
