package com.lpg.mstest.domain.model

data class BenchmarkResult(
    val type: BenchmarkType,
    val speedMBps: Double,
    val durationMs: Long
)

data class CompleteBenchmarkResult(
    val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val config: BenchmarkConfig,
    val results: List<BenchmarkResult>,
    val deviceInfo: DeviceInfo
) {
    val averageReadSpeed: Double
        get() = results
            .filter { it.type == BenchmarkType.SEQUENTIAL_READ || it.type == BenchmarkType.RANDOM_READ_4K }
            .map { it.speedMBps }
            .average()
            .takeIf { !it.isNaN() } ?: 0.0

    val averageWriteSpeed: Double
        get() = results
            .filter { it.type == BenchmarkType.SEQUENTIAL_WRITE || it.type == BenchmarkType.RANDOM_WRITE_4K }
            .map { it.speedMBps }
            .average()
            .takeIf { !it.isNaN() } ?: 0.0
}