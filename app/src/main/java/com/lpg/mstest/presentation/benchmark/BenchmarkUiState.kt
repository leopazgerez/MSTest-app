package com.lpg.mstest.presentation.benchmark

import com.lpg.mstest.domain.model.BenchmarkProgress
import com.lpg.mstest.domain.model.BenchmarkType
import com.lpg.mstest.domain.model.BufferSize
import com.lpg.mstest.domain.model.CompleteBenchmarkResult
import com.lpg.mstest.domain.model.ExternalStorageInfo
import com.lpg.mstest.domain.model.StorageType

data class BenchmarkUiState(
    val selectedStorageType: StorageType = StorageType.INTERNAL,
    val selectedBufferSize: BufferSize = BufferSize.SIZE_128KB,
    val fileSizeMB: Int = 1000,
    val iterations: Int = 3,
    val isRunning: Boolean = false,
    val progress: BenchmarkProgress? = null,
    val result: CompleteBenchmarkResult? = null,
    val error: String? = null,
    val hasExternalStorage: Boolean = false,
    val hasPermission: Boolean = true,
    val availableExternalStorages: List<ExternalStorageInfo> = emptyList(),
    val selectedExternalStorageId: String? = null
)