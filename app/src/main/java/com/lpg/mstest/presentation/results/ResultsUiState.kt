package com.lpg.mstest.presentation.results

import com.lpg.mstest.domain.model.CompleteBenchmarkResult

data class ResultsUiState(
    val results: List<CompleteBenchmarkResult> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val selectedResult: CompleteBenchmarkResult? = null
)