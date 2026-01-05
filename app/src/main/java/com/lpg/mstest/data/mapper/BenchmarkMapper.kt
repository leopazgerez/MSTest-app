package com.lpg.mstest.data.mapper

import com.lpg.mstest.data.local.entity.BenchmarkResultEntity
import com.lpg.mstest.domain.model.BenchmarkConfig
import com.lpg.mstest.domain.model.BenchmarkResult
import com.lpg.mstest.domain.model.BenchmarkType
import com.lpg.mstest.domain.model.BufferSize
import com.lpg.mstest.domain.model.CompleteBenchmarkResult
import com.lpg.mstest.domain.model.DeviceInfo
import com.lpg.mstest.domain.model.ExternalStorageInfo
import com.lpg.mstest.domain.model.StorageType

fun CompleteBenchmarkResult.toEntity(): BenchmarkResultEntity {
    return BenchmarkResultEntity(
        id = id,
        timestamp = timestamp,
        storageType = config.storageType.name,
        bufferSizeBytes = config.bufferSize.bytes,
        fileSizeMB = config.fileSizeMB,
        iterations = config.iterations,
        sequentialReadSpeed = results.find { it.type == BenchmarkType.SEQUENTIAL_READ }?.speedMBps ?: 0.0,
        sequentialWriteSpeed = results.find { it.type == BenchmarkType.SEQUENTIAL_WRITE }?.speedMBps ?: 0.0,
        randomRead4KSpeed = results.find { it.type == BenchmarkType.RANDOM_READ_4K }?.speedMBps ?: 0.0,
        randomWrite4KSpeed = results.find { it.type == BenchmarkType.RANDOM_WRITE_4K }?.speedMBps ?: 0.0,
        deviceModel = deviceInfo.model,
        deviceManufacturer = deviceInfo.manufacturer,
        androidVersion = deviceInfo.androidVersion,
        totalInternalStorageGB = deviceInfo.totalInternalStorageGB,
        availableInternalStorageGB = deviceInfo.availableInternalStorageGB,
        totalExternalStorageGB = deviceInfo.totalExternalStorageGB,
        availableExternalStorageGB = deviceInfo.availableExternalStorageGB,
        // Guardar info específica del almacenamiento externo
        externalStorageId = deviceInfo.externalStorgeInfo?.id,
        externalStorageName = deviceInfo.externalStorgeInfo?.displayName,
        externalStoragePath = deviceInfo.externalStorgeInfo?.path,
        externalStorageIsRemovable = deviceInfo.externalStorgeInfo?.isRemovable,
        externalStorageIsPrimary = deviceInfo.externalStorgeInfo?.isPrimary
    )
}

fun BenchmarkResultEntity.toDomain(): CompleteBenchmarkResult {
    val results = buildList {
        if (sequentialReadSpeed > 0) {
            add(
                BenchmarkResult(
                    type = BenchmarkType.SEQUENTIAL_READ,
                    speedMBps = sequentialReadSpeed,
                    durationMs = 0
                )
            )
        }
        if (sequentialWriteSpeed > 0) {
            add(
                BenchmarkResult(
                    type = BenchmarkType.SEQUENTIAL_WRITE,
                    speedMBps = sequentialWriteSpeed,
                    durationMs = 0
                )
            )
        }
        if (randomRead4KSpeed > 0) {
            add(
                BenchmarkResult(
                    type = BenchmarkType.RANDOM_READ_4K,
                    speedMBps = randomRead4KSpeed,
                    durationMs = 0
                )
            )
        }
        if (randomWrite4KSpeed > 0) {
            add(
                BenchmarkResult(
                    type = BenchmarkType.RANDOM_WRITE_4K,
                    speedMBps = randomWrite4KSpeed,
                    durationMs = 0
                )
            )
        }
    }

    val externalInfo = if (externalStorageId != null) {
        ExternalStorageInfo(
            id = externalStorageId,
            displayName = externalStorageName ?: "External Storage",
            path = externalStoragePath ?: "",
            totalSpaceGB = totalExternalStorageGB ?: 0.0,
            availableSpaceGB = availableExternalStorageGB ?: 0.0,
            isRemovable = externalStorageIsRemovable ?: true,
            isPrimary = externalStorageIsPrimary ?: false
        )
    } else null

    return CompleteBenchmarkResult(
        id = id,
        timestamp = timestamp,
        config = BenchmarkConfig(
            storageType = StorageType.valueOf(storageType),
            bufferSize = BufferSize.fromBytes(bufferSizeBytes) ?: BufferSize.SIZE_4KB,
            fileSizeMB = fileSizeMB,
            iterations = iterations
        ),
        results = results,
        deviceInfo = DeviceInfo(
            model = deviceModel,
            manufacturer = deviceManufacturer,
            androidVersion = androidVersion,
            totalInternalStorageGB = totalInternalStorageGB,
            availableInternalStorageGB = availableInternalStorageGB,
            totalExternalStorageGB = totalExternalStorageGB,
            availableExternalStorageGB = availableExternalStorageGB,
            externalStorgeInfo = externalInfo
        )
    )
}
