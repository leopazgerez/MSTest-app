package com.lpg.mstest.domain.model

data class BenchmarkProgress(
    val currentTest: BenchmarkType,
    val currentIteration: Int,
    val totalIterations: Int,
    val progressPercentage: Int,
    val currentSpeed: Double = 0.0
)