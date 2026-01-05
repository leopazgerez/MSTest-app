package com.lpg.mstest.domain.usecase

import com.lpg.mstest.domain.model.BenchmarkConfig
import com.lpg.mstest.domain.model.BenchmarkProgress
import com.lpg.mstest.domain.repository.BenchmarkRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class RunBenchmarkUseCase @Inject constructor(
    private val benchmarkRepository: BenchmarkRepository
) {
    suspend operator fun invoke(config: BenchmarkConfig): Flow<BenchmarkProgress> {
        return benchmarkRepository.runBenchmark(config)
    }
}