package com.lpg.mstest.presentation.benchmark

import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lpg.mstest.domain.model.BenchmarkConfig
import com.lpg.mstest.domain.model.BufferSize
import com.lpg.mstest.domain.model.StorageType
import com.lpg.mstest.domain.repository.StorageRepository
import com.lpg.mstest.domain.usecase.RunBenchmarkUseCase
import com.lpg.mstest.domain.usecase.SaveBenchmarkResultUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BenchmarkViewModel @Inject constructor(
    private val runBenchmarkUseCase: RunBenchmarkUseCase,
    private val saveResultUseCase: SaveBenchmarkResultUseCase,
    private val getBenchmarkResultUseCase: com.lpg.mstest.domain.usecase.GetBenchmarkResultUseCase,
    private val storageRepository: StorageRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(BenchmarkUiState(hasPermission = true))
    val uiState: StateFlow<BenchmarkUiState> = _uiState.asStateFlow()

    init {
        loadExternalStorages()
    }

    private fun loadExternalStorages() {
        viewModelScope.launch {
            val externalStorages = storageRepository.getAvailableExternalStorages()
            Log.d(TAG, "External storages found: ${externalStorages.size}")
            externalStorages.forEach { storage ->
                Log.d(TAG, "  - ${storage.displayName}: ${storage.totalSpaceGB} GB")
            }

            _uiState.update {
                it.copy(
                    hasExternalStorage = externalStorages.isNotEmpty(),
                    availableExternalStorages = externalStorages,
                    // Seleccionar automáticamente el primer almacenamiento si solo hay uno
                    selectedExternalStorageId = if (externalStorages.size == 1) externalStorages.first().id else null
                )
            }
        }
    }

    fun onExternalStorageSelected(storageId: String) {
        _uiState.update { it.copy(selectedExternalStorageId = storageId) }
    }

    fun onStorageTypeSelected(storageType: StorageType) {
        _uiState.update { it.copy(selectedStorageType = storageType) }
    }

    fun onBufferSizeSelected(bufferSize: BufferSize) {
        _uiState.update { it.copy(selectedBufferSize = bufferSize) }
    }

    fun onFileSizeChanged(sizeMB: Int) {
        _uiState.update { it.copy(fileSizeMB = sizeMB) }
    }

    fun onIterationsChanged(iterations: Int) {
        _uiState.update { it.copy(iterations = iterations) }
    }

    fun startBenchmark() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isRunning = true,
                    error = null,
                    result = null,
                    progress = null
                )
            }

            val config = BenchmarkConfig(
                storageType = _uiState.value.selectedStorageType,
                bufferSize = _uiState.value.selectedBufferSize,
                fileSizeMB = _uiState.value.fileSizeMB,
                iterations = _uiState.value.iterations,
                externalStorageId = if (_uiState.value.selectedStorageType == StorageType.EXTERNAL) {
                    _uiState.value.selectedExternalStorageId
                } else null
            )

            try {
                Log.d(TAG, "Iniciando benchmark con config: $config")

                // Ejecutar benchmark y recolectar progreso
                runBenchmarkUseCase(config)
                    .catch { error ->
                        Log.e(TAG, "Error durante el benchmark", error)
                        _uiState.update {
                            it.copy(
                                isRunning = false,
                                error = error.message ?: "Unknown error occurred"
                            )
                        }
                    }
                    .collect { progress ->
                        _uiState.update { it.copy(progress = progress) }
                    }


                // Obtener el resultado completo del benchmark
                Log.d(TAG, "Benchmark finalizado, obteniendo resultado...")
                val result = getBenchmarkResultUseCase()
                Log.d(TAG, "Resultado obtenido: $result")

                // Actualizar UI state con el resultado
                _uiState.update {
                    it.copy(
                        isRunning = false,
                        result = result
                    )
                }

                // Guardar automáticamente en la base de datos
                if (result != null) {
                    Log.d(TAG, "Guardando resultado automáticamente...")
                    saveResultUseCase(result)
                } else {
                    Log.w(TAG, "No hay resultado para guardar")
                }

            } catch (e: Exception) {
                Log.e(TAG, "Excepción durante el benchmark", e)
                _uiState.update {
                    it.copy(
                        isRunning = false,
                        error = e.message ?: "Unknown error occurred"
                    )
                }
            }
        }
    }

    fun saveCurrentResult() {
        viewModelScope.launch {
            _uiState.value.result?.let { result ->
                saveResultUseCase(result)
            }

        }
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }

    /**
     * Crea un intent para solicitar acceso SAF al almacenamiento seleccionado (Android 11+)
     */
    fun createStorageAccessIntent(): Intent? {
        val storageId = _uiState.value.selectedExternalStorageId ?: run {
            Log.w(TAG, "No storage selected for access request")
            return null
        }

        return viewModelScope.launch {
            storageRepository.createAccessIntent(storageId)
        }.let { null } // Retornar null temporalmente, se manejará de forma suspendida
    }

    /**
     * Versión suspendida para obtener el intent de acceso
     */
    suspend fun getStorageAccessIntent(): Intent? {
        val storageId = _uiState.value.selectedExternalStorageId ?: run {
            Log.w(TAG, "No storage selected for access request")
            return null
        }

        return storageRepository.createAccessIntent(storageId)
    }

    /**
     * Registra el URI otorgado por el usuario después de la solicitud SAF
     */
    fun onStorageAccessGranted(uri: Uri) {
        viewModelScope.launch {
            val storageId = _uiState.value.selectedExternalStorageId
            if (storageId != null) {
                try {
                    storageRepository.registerStorageUri(storageId, uri)
                    Log.d(TAG, "Storage access granted and registered for $storageId")

                    // Recargar la lista de almacenamientos para actualizar el estado
                    loadExternalStorages()
                } catch (e: Exception) {
                    Log.e(TAG, "Error registering storage URI", e)
                    _uiState.update {
                        it.copy(error = "Error granting access: ${e.message}")
                    }
                }
            } else {
                Log.w(TAG, "No storage ID when access was granted")
            }
        }
    }

    /**
     * Verifica si el almacenamiento seleccionado requiere solicitud de acceso SAF
     */
    fun selectedStorageRequiresAccess(): Boolean {
        val storageId = _uiState.value.selectedExternalStorageId ?: return false
        val storage = _uiState.value.availableExternalStorages.firstOrNull { it.id == storageId }
        return storage?.requiresAccessRequest == true
    }

    companion object {
        private const val TAG = "BenchmarkViewModel"
    }
}
