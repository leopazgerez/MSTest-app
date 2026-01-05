package com.lpg.mstest.domain.model

data class BenchmarkConfig(
    val storageType: StorageType,
    val bufferSize: BufferSize,
    val fileSizeMB: Int = 1000,
    val iterations: Int = 3,
    val externalStorageId: String? = null // ID del almacenamiento externo específico (para múltiples SD/USB)
)