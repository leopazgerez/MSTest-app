package com.lpg.mstest.presentation.results

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lpg.mstest.domain.model.CompleteBenchmarkResult
import com.lpg.mstest.domain.usecase.GetBenchmarkResultsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ResultsViewModel @Inject constructor(
    private val getBenchmarkResultsUseCase: GetBenchmarkResultsUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ResultsUiState())
    val uiState: StateFlow<ResultsUiState> = _uiState.asStateFlow()

    init {
        loadResults()
    }

    private fun loadResults() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            getBenchmarkResultsUseCase()
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = error.message ?: "Failed to load results"
                        )
                    }
                }
                .collect { results ->
                    _uiState.update {
                        it.copy(
                            results = results,
                            isLoading = false
                        )
                    }
                }
        }
    }

    fun onResultSelected(result: CompleteBenchmarkResult) {
        _uiState.update { it.copy(selectedResult = result) }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedResult = null) }
    }
}
