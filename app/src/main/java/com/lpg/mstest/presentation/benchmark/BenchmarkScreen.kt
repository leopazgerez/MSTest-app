package com.lpg.mstest.presentation.benchmark

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.lpg.mstest.domain.model.BufferSize
import com.lpg.mstest.domain.model.StorageType
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BenchmarkScreen(
    onNavigateToResults: () -> Unit,
    viewModel: BenchmarkViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()

    // ActivityResultLauncher para solicitar acceso SAF
    val storageAccessLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        uri?.let { viewModel.onStorageAccessGranted(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Storage Benchmark") },
                actions = {
                    TextButton(onClick = onNavigateToResults) {
                        Text("Results")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (uiState.isRunning) {
                BenchmarkProgressCard(uiState)
            } else {
                BenchmarkConfigCard(
                    uiState = uiState,
                    onStorageTypeSelected = viewModel::onStorageTypeSelected,
                    onBufferSizeSelected = viewModel::onBufferSizeSelected,
                    onFileSizeChanged = viewModel::onFileSizeChanged,
                    onIterationsChanged = viewModel::onIterationsChanged,
                    onExternalStorageSelected = viewModel::onExternalStorageSelected
                )

                // Mostrar botón de acceso si el almacenamiento seleccionado lo requiere
                val selectedStorage = uiState.availableExternalStorages.firstOrNull {
                    it.id == uiState.selectedExternalStorageId
                }

                if (uiState.selectedStorageType == StorageType.EXTERNAL && selectedStorage?.requiresAccessRequest == true) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    "Storage Access Required",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Text(
                                "This external storage requires your permission to access. Android 11+ requires explicit user consent for external storage access.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Button(
                                onClick = {
                                    scope.launch {
                                        val intent = viewModel.getStorageAccessIntent()
                                        intent?.let { storageAccessLauncher.launch(null) }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Grant Access to ${selectedStorage.displayName}")
                            }
                        }
                    }
                }

                Button(
                    onClick = { viewModel.startBenchmark() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = uiState.hasPermission && !(selectedStorage?.requiresAccessRequest == true)
                ) {
                    Text("Start Benchmark")
                }

                if (uiState.result != null) {
                    BenchmarkResultCard(uiState)
                }
            }

            uiState.error?.let { error ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            "Error",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(onClick = { viewModel.dismissError() }) {
                            Text("Dismiss")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BenchmarkConfigCard(
    uiState: BenchmarkUiState,
    onStorageTypeSelected: (StorageType) -> Unit,
    onBufferSizeSelected: (BufferSize) -> Unit,
    onFileSizeChanged: (Int) -> Unit,
    onIterationsChanged: (Int) -> Unit,
    onExternalStorageSelected: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Configuration",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text("Storage Type", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = uiState.selectedStorageType == StorageType.INTERNAL,
                    onClick = { onStorageTypeSelected(StorageType.INTERNAL) },
                    label = { Text("Internal") }
                )
                FilterChip(
                    selected = uiState.selectedStorageType == StorageType.EXTERNAL,
                    onClick = { onStorageTypeSelected(StorageType.EXTERNAL) },
                    label = { Text("External (${uiState.availableExternalStorages.size})") },
                    enabled = uiState.hasExternalStorage
                )
            }

            // Selector de almacenamiento externo específico si hay múltiples
            if (uiState.selectedStorageType == StorageType.EXTERNAL && uiState.availableExternalStorages.size > 1) {
                Text("Select External Storage", style = MaterialTheme.typography.titleMedium)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.availableExternalStorages.forEach { storage ->
                        FilterChip(
                            selected = uiState.selectedExternalStorageId == storage.id,
                            onClick = { onExternalStorageSelected(storage.id) },
                            label = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(storage.displayName, style = MaterialTheme.typography.bodyMedium)
                                        if (!storage.requiresAccessRequest && storage.totalSpaceGB != null) {
                                            Text(
                                                "%.1f GB / %.1f GB".format(
                                                    storage.availableSpaceGB ?: 0.0,
                                                    storage.totalSpaceGB
                                                ),
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        } else if (storage.requiresAccessRequest) {
                                            Text(
                                                "Access required",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    if (storage.requiresAccessRequest) {
                                        Icon(
                                            Icons.Default.Lock,
                                            contentDescription = "Access required",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Text("Buffer Size", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BufferSize.entries.forEach { size ->
                    FilterChip(
                        selected = uiState.selectedBufferSize == size,
                        onClick = { onBufferSizeSelected(size) },
                        label = { Text(size.displayName) }
                    )
                }
            }

            Text("File Size: ${uiState.fileSizeMB} MB", style = MaterialTheme.typography.titleMedium)
            Slider(
                value = uiState.fileSizeMB.toFloat(),
                onValueChange = { onFileSizeChanged(it.toInt()) },
                valueRange = 1000f..5000f,
                steps = 3
            )

            Text("Iterations: ${uiState.iterations}", style = MaterialTheme.typography.titleMedium)
            Slider(
                value = uiState.iterations.toFloat(),
                onValueChange = { onIterationsChanged(it.toInt()) },
                valueRange = 1f..5f,
                steps = 3
            )
        }
    }
}

@Composable
private fun BenchmarkProgressCard(uiState: BenchmarkUiState) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Running Benchmark...",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            uiState.progress?.let { progress ->
                Text(
                    "Test: ${progress.currentTest.name.replace("_", " ")}",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    "Iteration: ${progress.currentIteration}/${progress.totalIterations}",
                    style = MaterialTheme.typography.bodyLarge
                )
                LinearProgressIndicator(
                    progress = { progress.progressPercentage / 100f },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("${progress.progressPercentage}%")

                if (progress.currentSpeed > 0) {
                    Text(
                        "Current Speed: %.2f MB/s".format(progress.currentSpeed),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            CircularProgressIndicator()
        }
    }
}

@Composable
private fun BenchmarkResultCard(uiState: BenchmarkUiState) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Results",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            uiState.result?.let { result ->
                result.results.forEach { benchmarkResult ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            benchmarkResult.type.name.replace("_", " "),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            "%.2f MB/s".format(benchmarkResult.speedMBps),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Avg Read Speed",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "%.2f MB/s".format(result.averageReadSpeed),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Avg Write Speed",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "%.2f MB/s".format(result.averageWriteSpeed),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}
