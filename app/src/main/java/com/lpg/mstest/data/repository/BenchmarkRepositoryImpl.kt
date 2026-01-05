package com.lpg.mstest.data.repository

import android.util.Log
import com.lpg.mstest.data.benchmark.BenchmarkEngine
import com.lpg.mstest.data.datasource.StorageDataSource
import com.lpg.mstest.data.local.dao.BenchmarkResultDao
import com.lpg.mstest.data.mapper.toDomain
import com.lpg.mstest.data.mapper.toEntity
import com.lpg.mstest.domain.model.BenchmarkConfig
import com.lpg.mstest.domain.model.BenchmarkProgress
import com.lpg.mstest.domain.model.CompleteBenchmarkResult
import com.lpg.mstest.domain.repository.BenchmarkRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import javax.inject.Inject

class BenchmarkRepositoryImpl @Inject constructor(
    private val benchmarkEngine: BenchmarkEngine,
    private val storageDataSource: StorageDataSource,
    private val benchmarkResultDao: BenchmarkResultDao
) : BenchmarkRepository {

    private var latestResult: CompleteBenchmarkResult? = null

    override suspend fun runBenchmark(config: BenchmarkConfig): Flow<BenchmarkProgress> {
        // Usar getWorkingDirectory que maneja tanto File directo como SAF URIs
        val storagePath = storageDataSource.getWorkingDirectory(config.storageType, config.externalStorageId)
            ?: throw IllegalStateException("Storage path not available for ${config.storageType}")

        var finalResults: CompleteBenchmarkResult? = null

        return benchmarkEngine.runBenchmark(storagePath.absolutePath, config)
            .map { engineResult ->
               // if (engineResult.completedResults.size == 4) {
                    val deviceInfo = storageDataSource.getDeviceInfo()
                    finalResults = CompleteBenchmarkResult(
                        timestamp = System.currentTimeMillis(),
                        config = config,
                        results = engineResult.completedResults,
                        deviceInfo = deviceInfo
                    )
              //  }
                engineResult.progress
            }
            .onCompletion {
                Log.d("BenchmarkRepository", "Benchmark completed, finalResults: $finalResults")
                if (it == null && finalResults != null) {
                    latestResult = finalResults
                }
            }
    }

    override suspend fun getBenchmarkResult(): CompleteBenchmarkResult? {
        return latestResult
    }

    override suspend fun saveResult(result: CompleteBenchmarkResult) {
        benchmarkResultDao.insertResult(result.toEntity())
    }

    override suspend fun getAllResults(): Flow<List<CompleteBenchmarkResult>> {
        return benchmarkResultDao.getAllResults().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun deleteResult(id: Long) {
        benchmarkResultDao.deleteResult(id)
    }

    override suspend fun clearAllResults() {
        benchmarkResultDao.clearAll()
    }
}