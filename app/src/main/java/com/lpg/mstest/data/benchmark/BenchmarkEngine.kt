package com.lpg.mstest.data.benchmark

import com.lpg.mstest.domain.model.BenchmarkConfig
import com.lpg.mstest.domain.model.BenchmarkProgress
import com.lpg.mstest.domain.model.BenchmarkResult
import com.lpg.mstest.domain.model.BenchmarkType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import java.io.RandomAccessFile
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlin.random.Random

data class BenchmarkEngineResult(
    val progress: BenchmarkProgress,
    val completedResults: List<BenchmarkResult>
)

class BenchmarkEngine @Inject constructor() {

    suspend fun runBenchmark(
        storagePath: String,
        config: BenchmarkConfig
    ): Flow<BenchmarkEngineResult> = flow {
        val testFile = File(storagePath, "benchmark_test_${System.currentTimeMillis()}.tmp")
        val results = mutableListOf<BenchmarkResult>()
        val totalTests = 4
        var currentTestIndex = 0

        try {
            val writeResult = performSequentialWrite(testFile, config) { iteration, speed ->
                val progress = calculateProgress(currentTestIndex, iteration, config.iterations, totalTests)
                emit(
                    BenchmarkEngineResult(
                        progress = BenchmarkProgress(
                            currentTest = BenchmarkType.SEQUENTIAL_WRITE,
                            currentIteration = iteration,
                            totalIterations = config.iterations,
                            progressPercentage = progress,
                            currentSpeed = speed
                        ),
                        completedResults = results.toList()
                    )
                )
            }
            results.add(writeResult)
            currentTestIndex++

            val readResult = performSequentialRead(testFile, config) { iteration, speed ->
                val progress = calculateProgress(currentTestIndex, iteration, config.iterations, totalTests)
                emit(
                    BenchmarkEngineResult(
                        progress = BenchmarkProgress(
                            currentTest = BenchmarkType.SEQUENTIAL_READ,
                            currentIteration = iteration,
                            totalIterations = config.iterations,
                            progressPercentage = progress,
                            currentSpeed = speed
                        ),
                        completedResults = results.toList()
                    )
                )
            }
            results.add(readResult)
            currentTestIndex++

            val randomWriteResult = performRandomWrite4K(testFile, config) { iteration, speed ->
                val progress = calculateProgress(currentTestIndex, iteration, config.iterations, totalTests)
                emit(
                    BenchmarkEngineResult(
                        progress = BenchmarkProgress(
                            currentTest = BenchmarkType.RANDOM_WRITE_4K,
                            currentIteration = iteration,
                            totalIterations = config.iterations,
                            progressPercentage = progress,
                            currentSpeed = speed
                        ),
                        completedResults = results.toList()
                    )
                )
            }
            results.add(randomWriteResult)
            currentTestIndex++

            val randomReadResult = performRandomRead4K(testFile, config) { iteration, speed ->
                val progress = calculateProgress(currentTestIndex, iteration, config.iterations, totalTests)
                emit(
                    BenchmarkEngineResult(
                        progress = BenchmarkProgress(
                            currentTest = BenchmarkType.RANDOM_READ_4K,
                            currentIteration = iteration,
                            totalIterations = config.iterations,
                            progressPercentage = progress,
                            currentSpeed = speed
                        ),
                        completedResults = results.toList()
                    )
                )
            }
            results.add(randomReadResult)

        } finally {
            if (testFile.exists()) {
                testFile.delete()
            }
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun performSequentialWrite(
        file: File,
        config: BenchmarkConfig,
        onProgress: suspend (iteration: Int, speed: Double) -> Unit
    ): BenchmarkResult {
        val speeds = mutableListOf<Double>()
        var totalDuration = 0L

        repeat(config.iterations) { iteration ->
            val buffer = ByteArray(config.bufferSize.bytes)
            Random.nextBytes(buffer)
            val totalBytes = config.fileSizeMB * 1024 * 1024L

            val startTime = System.nanoTime()
            file.outputStream().use { output ->
                var written = 0L
                while (written < totalBytes) {
                    output.write(buffer)
                    written += buffer.size
                }
                output.fd.sync()
            }
            val duration = (System.nanoTime() - startTime) / 1_000_000
            val speedMBps = (totalBytes / 1024.0 / 1024.0) / (duration / 1000.0)

            speeds.add(speedMBps)
            totalDuration += duration
            onProgress(iteration + 1, speedMBps)
        }

        return BenchmarkResult(
            type = BenchmarkType.SEQUENTIAL_WRITE,
            speedMBps = speeds.average(),
            durationMs = totalDuration / config.iterations
        )
    }

    private suspend fun performSequentialRead(
        file: File,
        config: BenchmarkConfig,
        onProgress: suspend (iteration: Int, speed: Double) -> Unit
    ): BenchmarkResult {
        val speeds = mutableListOf<Double>()
        var totalDuration = 0L

        repeat(config.iterations) { iteration ->
            val buffer = ByteArray(config.bufferSize.bytes)
            val totalBytes = file.length()

            val startTime = System.nanoTime()
            file.inputStream().use { input ->
                while (input.read(buffer) != -1) {
                    // Just reading
                }
            }
            val duration = (System.nanoTime() - startTime) / 1_000_000
            val speedMBps = (totalBytes / 1024.0 / 1024.0) / (duration / 1000.0)

            speeds.add(speedMBps)
            totalDuration += duration
            onProgress(iteration + 1, speedMBps)
        }

        return BenchmarkResult(
            type = BenchmarkType.SEQUENTIAL_READ,
            speedMBps = speeds.average(),
            durationMs = totalDuration / config.iterations
        )
    }

    private suspend fun performRandomWrite4K(
        file: File,
        config: BenchmarkConfig,
        onProgress: suspend (iteration: Int, speed: Double) -> Unit
    ): BenchmarkResult {
        val speeds = mutableListOf<Double>()
        var totalDuration = 0L
        val blockSize = 4 * 1024
        val buffer = ByteArray(blockSize)

        repeat(config.iterations) { iteration ->
            Random.nextBytes(buffer)
            val fileSize = file.length()
            val numBlocks = 1000

            val startTime = System.nanoTime()
            RandomAccessFile(file, "rw").use { raf ->
                repeat(numBlocks) {
                    val position = Random.nextLong(0, maxOf(1, fileSize - blockSize))
                    raf.seek(position)
                    raf.write(buffer)
                }
                raf.fd.sync()
            }
            val duration = (System.nanoTime() - startTime) / 1_000_000
            val totalBytes = numBlocks * blockSize.toLong()
            val speedMBps = (totalBytes / 1024.0 / 1024.0) / (duration / 1000.0)

            speeds.add(speedMBps)
            totalDuration += duration
            onProgress(iteration + 1, speedMBps)
        }

        return BenchmarkResult(
            type = BenchmarkType.RANDOM_WRITE_4K,
            speedMBps = speeds.average(),
            durationMs = totalDuration / config.iterations
        )
    }

    private suspend fun performRandomRead4K(
        file: File,
        config: BenchmarkConfig,
        onProgress: suspend (iteration: Int, speed: Double) -> Unit
    ): BenchmarkResult {
        val speeds = mutableListOf<Double>()
        var totalDuration = 0L
        val blockSize = 4 * 1024
        val buffer = ByteArray(blockSize)

        repeat(config.iterations) { iteration ->
            val fileSize = file.length()
            val numBlocks = 1000

            val startTime = System.nanoTime()
            RandomAccessFile(file, "r").use { raf ->
                repeat(numBlocks) {
                    val position = Random.nextLong(0, maxOf(1, fileSize - blockSize))
                    raf.seek(position)
                    raf.read(buffer)
                }
            }
            val duration = (System.nanoTime() - startTime) / 1_000_000
            val totalBytes = numBlocks * blockSize.toLong()
            val speedMBps = (totalBytes / 1024.0 / 1024.0) / (duration / 1000.0)

            speeds.add(speedMBps)
            totalDuration += duration
            onProgress(iteration + 1, speedMBps)
        }

        return BenchmarkResult(
            type = BenchmarkType.RANDOM_READ_4K,
            speedMBps = speeds.average(),
            durationMs = totalDuration / config.iterations
        )
    }

    private fun calculateProgress(
        currentTestIndex: Int,
        currentIteration: Int,
        totalIterations: Int,
        totalTests: Int
    ): Int {
        val testProgress = (currentTestIndex.toDouble() / totalTests) * 100
        val iterationProgress = (currentIteration.toDouble() / totalIterations) * (100.0 / totalTests)
        return (testProgress + iterationProgress).roundToInt()
    }
}
