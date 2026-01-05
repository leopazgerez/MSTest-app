package com.lpg.mstest.domain.repository

import com.lpg.mstest.domain.model.BenchmarkConfig
import com.lpg.mstest.domain.model.BenchmarkProgress
import com.lpg.mstest.domain.model.CompleteBenchmarkResult
import kotlinx.coroutines.flow.Flow

interface BenchmarkRepository {
    suspend fun runBenchmark(config: BenchmarkConfig): Flow<BenchmarkProgress>
    suspend fun getBenchmarkResult(): CompleteBenchmarkResult?
    suspend fun saveResult(result: CompleteBenchmarkResult)
    suspend fun getAllResults(): Flow<List<CompleteBenchmarkResult>>
    suspend fun deleteResult(id: Long)
    suspend fun clearAllResults()
}