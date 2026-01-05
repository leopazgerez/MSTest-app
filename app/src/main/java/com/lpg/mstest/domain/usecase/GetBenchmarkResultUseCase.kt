package com.lpg.mstest.domain.usecase

import com.lpg.mstest.domain.model.CompleteBenchmarkResult
import com.lpg.mstest.domain.repository.BenchmarkRepository
import javax.inject.Inject

class GetBenchmarkResultUseCase @Inject constructor(
    private val benchmarkRepository: BenchmarkRepository
) {
    suspend operator fun invoke(): CompleteBenchmarkResult? {
        return benchmarkRepository.getBenchmarkResult()
    }
}
