package com.lpg.mstest.domain.usecase

import android.util.Log
import com.lpg.mstest.domain.model.CompleteBenchmarkResult
import com.lpg.mstest.domain.repository.BenchmarkRepository
import javax.inject.Inject

class SaveBenchmarkResultUseCase @Inject constructor(
    private val benchmarkRepository: BenchmarkRepository
) {
    suspend operator fun invoke(result: CompleteBenchmarkResult) {
        benchmarkRepository.saveResult(result)
    }

}