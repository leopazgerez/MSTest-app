package com.lpg.mstest.domain.usecase

import com.lpg.mstest.domain.model.CompleteBenchmarkResult
import com.lpg.mstest.domain.repository.BenchmarkRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetBenchmarkResultsUseCase @Inject constructor(
    private val benchmarkRepository: BenchmarkRepository
) {
    suspend operator fun invoke(): Flow<List<CompleteBenchmarkResult>> {
        return benchmarkRepository.getAllResults()
    }
}