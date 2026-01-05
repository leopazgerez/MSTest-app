package com.lpg.mstest.data.datasource

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import android.os.storage.StorageVolume
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import com.lpg.mstest.data.manager.StorageUriManager
import com.lpg.mstest.domain.model.DeviceInfo
import com.lpg.mstest.domain.model.ExternalStorageInfo
import com.lpg.mstest.domain.model.StorageType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.runBlocking
import java.io.File
import javax.inject.Inject

class StorageDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val storageUriManager: StorageUriManager
) {
    companion object {
        private const val TAG = "StorageDataSource"
    }
    /**
     * Obtiene lista de todos los almacenamientos externos disponibles con su información
     * Compatibilidad: Android 8+ (API 26+)
     * - Android < 11: usa getExternalFilesDirs directamente
     * - Android >= 11: intenta getExternalFilesDirs, y si falla, marca como requiresAccessRequest
     */
    fun getAvailableExternalStorages(): List<ExternalStorageInfo> {
        val storageList = mutableListOf<ExternalStorageInfo>()

        Log.d(TAG, "=== Detecting External Storages ===")
        Log.d(TAG, "Android Version: ${Build.VERSION.SDK_INT}")

        val externalDirs = context.getExternalFilesDirs(null)
        Log.d(TAG, "getExternalFilesDirs returned ${externalDirs.size} directories")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as StorageManager
            val storageVolumes = storageManager.storageVolumes

            Log.d(TAG, "StorageManager has ${storageVolumes.size} volumes")

            storageVolumes.forEachIndexed { volumeIndex, volume ->
                Log.d(TAG, "Volume[$volumeIndex]:")
                Log.d(TAG, "  - Description: ${volume.getDescription(context)}")
                Log.d(TAG, "  - isPrimary: ${volume.isPrimary}")
                Log.d(TAG, "  - isRemovable: ${volume.isRemovable}")
                Log.d(TAG, "  - uuid: ${volume.uuid}")
                Log.d(TAG, "  - state: ${volume.state}")

                // Solo procesar volúmenes externos (no primarios) que estén montados
                if (!volume.isPrimary && volume.state == Environment.MEDIA_MOUNTED) {
                    val storageId = volume.uuid ?: "external_$volumeIndex"

                    // Primero intentar con getExternalFilesDirs (funciona en Android < 11)
                    val matchingDir = externalDirs.firstOrNull { dir ->
                        dir != null && volume.uuid != null && dir.absolutePath.contains(volume.uuid!!)
                    }

                    Log.d(TAG, "  - Matching dir from getExternalFilesDirs: ${matchingDir?.absolutePath ?: "not found"}")

                    when {
                        // Caso 1: Tenemos directorio app-specific (Android < 11 o ya configurado)
                        matchingDir != null && matchingDir.exists() -> {
                            storageList.add(createStorageInfoFromFile(matchingDir, volume, volumeIndex))
                            Log.d(TAG, "  ✓ Using app-specific directory")
                        }

                        // Caso 2: Android 11+ sin directorio app-specific
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                            // Verificar si ya tenemos URI guardado de SAF
                            val savedUri = runBlocking { storageUriManager.getStorageUri(storageId) }

                            if (savedUri != null) {
                                // Tenemos acceso SAF previo
                                storageList.add(createStorageInfoFromUri(savedUri, volume, volumeIndex))
                                Log.d(TAG, "  ✓ Using saved SAF URI: $savedUri")
                            } else {
                                // Necesita solicitar acceso SAF
                                storageList.add(createStorageInfoRequiringAccess(volume, volumeIndex))
                                Log.w(TAG, "  ⚠ Requires SAF access request (Android ${Build.VERSION.SDK_INT})")
                            }
                        }

                        // Caso 3: Android < 11 pero sin directorio (inusual)
                        else -> {
                            Log.w(TAG, "  ✗ No directory found (unusual for Android < 11)")
                        }
                    }
                } else {
                    Log.d(TAG, "  - Skipping: isPrimary=${volume.isPrimary}, state=${volume.state}")
                }
            }
        } else {
            // Fallback para Android < N (aunque la app requiere API 26+)
            Log.w(TAG, "Android version < N, using getExternalFilesDirs fallback")
            externalDirs.drop(1).forEachIndexed { index, dir ->
                dir?.let {
                    if (it.exists() && it.canRead() && it.canWrite()) {
                        try {
                            val stat = StatFs(it.absolutePath)
                            storageList.add(
                                ExternalStorageInfo(
                                    id = "external_$index",
                                    displayName = "External Storage ${index + 1}",
                                    path = it.absolutePath,
                                    uri = null,
                                    totalSpaceGB = (stat.blockCountLong * stat.blockSizeLong) / 1024.0 / 1024.0 / 1024.0,
                                    availableSpaceGB = (stat.availableBlocksLong * stat.blockSizeLong) / 1024.0 / 1024.0 / 1024.0,
                                    isRemovable = true,
                                    isPrimary = false
                                )
                            )
                        } catch (e: Exception) {
                            Log.e(TAG, "Error getting storage info", e)
                        }
                    }
                }
            }
        }

        Log.d(TAG, "=== Total external storages found: ${storageList.size} ===")
        return storageList
    }

    /**
     * Crea ExternalStorageInfo desde un directorio File (Android < 11 o app-specific)
     */
    private fun createStorageInfoFromFile(
        dir: File,
        volume: StorageVolume,
        volumeIndex: Int
    ): ExternalStorageInfo {
        return try {
            val stat = StatFs(dir.absolutePath)
            ExternalStorageInfo(
                id = volume.uuid ?: "external_$volumeIndex",
                displayName = volume.getDescription(context),
                path = dir.absolutePath,
                uri = null,
                totalSpaceGB = (stat.blockCountLong * stat.blockSizeLong) / 1024.0 / 1024.0 / 1024.0,
                availableSpaceGB = (stat.availableBlocksLong * stat.blockSizeLong) / 1024.0 / 1024.0 / 1024.0,
                isRemovable = volume.isRemovable,
                isPrimary = volume.isPrimary,
                requiresAccessRequest = false
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error getting storage info from file: ${e.message}", e)
            createStorageInfoRequiringAccess(volume, volumeIndex)
        }
    }

    /**
     * Crea ExternalStorageInfo desde un URI de SAF (Android 11+)
     */
    private fun createStorageInfoFromUri(
        uri: Uri,
        volume: StorageVolume,
        volumeIndex: Int
    ): ExternalStorageInfo {
        return try {
            val documentFile = DocumentFile.fromTreeUri(context, uri)

            // Con SAF/DocumentFile no podemos obtener estadísticas precisas del volumen completo
            // Solo podemos obtener estadísticas de archivos individuales
            // Por lo tanto, dejamos totalGB y availableGB como null

            ExternalStorageInfo(
                id = volume.uuid ?: "external_$volumeIndex",
                displayName = volume.getDescription(context),
                path = null, // No hay path directo en Android 11+
                uri = uri,
                totalSpaceGB = null, // No disponible con SAF
                availableSpaceGB = null, // No disponible con SAF
                isRemovable = volume.isRemovable,
                isPrimary = volume.isPrimary,
                requiresAccessRequest = false
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error getting storage info from URI: ${e.message}", e)
            createStorageInfoRequiringAccess(volume, volumeIndex)
        }
    }

    /**
     * Crea ExternalStorageInfo que requiere solicitud de acceso SAF
     */
    private fun createStorageInfoRequiringAccess(
        volume: StorageVolume,
        volumeIndex: Int
    ): ExternalStorageInfo {
        return ExternalStorageInfo(
            id = volume.uuid ?: "external_$volumeIndex",
            displayName = volume.getDescription(context),
            path = null,
            uri = null,
            totalSpaceGB = null,
            availableSpaceGB = null,
            isRemovable = volume.isRemovable,
            isPrimary = volume.isPrimary,
            requiresAccessRequest = true
        )
    }

    /**
     * Registra un URI de SAF otorgado por el usuario para un almacenamiento
     * Debe llamarse después de que el usuario otorgue acceso mediante SAF
     */
    suspend fun registerStorageUri(storageId: String, uri: Uri) {
        // Tomar persistencia del permiso
        val takeFlags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        context.contentResolver.takePersistableUriPermission(uri, takeFlags)

        // Guardar en DataStore
        storageUriManager.saveStorageUri(storageId, uri)

        Log.d(TAG, "Registered SAF URI for storage $storageId: $uri")
    }

    /**
     * Crea un intent para solicitar acceso a un volumen de almacenamiento (Android 11+)
     */
    fun createAccessIntent(storageId: String): android.content.Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return null
        }

        val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as StorageManager
        val volume = storageManager.storageVolumes.firstOrNull {
            (it.uuid ?: "external_${storageManager.storageVolumes.indexOf(it)}") == storageId
        }

        return volume?.createOpenDocumentTreeIntent()
    }

    /**
     * Obtiene path de un almacenamiento externo específico por ID
     * Retorna null si el almacenamiento requiere acceso SAF
     */
    fun getExternalStorageById(id: String): File? {
        val storages = getAvailableExternalStorages()
        val storage = storages.firstOrNull { it.id == id }
        return storage?.path?.let { File(it) }
    }

    /**
     * Obtiene el primer almacenamiento externo real disponible (SD Card o USB OTG)
     * Retorna null si requiere acceso SAF en Android 11+
     */
    private fun getRealExternalStorage(): File? {
        val storages = getAvailableExternalStorages()
        val storage = storages.firstOrNull { !it.requiresAccessRequest }
        return storage?.path?.let { File(it) }
    }

    fun getDeviceInfo(): DeviceInfo {
        val internalStat = StatFs(context.filesDir.absolutePath)
        val internalTotalGB = (internalStat.blockCountLong * internalStat.blockSizeLong) / 1024.0 / 1024.0 / 1024.0
        val internalAvailableGB = (internalStat.availableBlocksLong * internalStat.blockSizeLong) / 1024.0 / 1024.0 / 1024.0

        // Obtener primer almacenamiento externo disponible
        val externalStorage = getAvailableExternalStorages().firstOrNull()

        return DeviceInfo(
            model = Build.MODEL,
            manufacturer = Build.MANUFACTURER,
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            totalInternalStorageGB = internalTotalGB,
            availableInternalStorageGB = internalAvailableGB,
            totalExternalStorageGB = externalStorage?.totalSpaceGB,
            availableExternalStorageGB = externalStorage?.availableSpaceGB,
            externalStorgeInfo = externalStorage,
        )
    }

    fun hasStoragePermission(): Boolean {
        // App-specific directories (filesDir and getExternalFilesDir) don't require permissions
        // since Android 4.4 (API 19). We always have access to these directories.
        return true
    }

    fun hasExternalStorage(): Boolean {
        return getRealExternalStorage() != null
    }

    fun getStoragePath(type: StorageType): File? {
        return when (type) {
            StorageType.INTERNAL -> {
                context.filesDir
            }
            StorageType.EXTERNAL -> {
                getRealExternalStorage()
            }
        }
    }

    fun getStoragePath(type: StorageType, externalStorageId: String?): File? {
        return when (type) {
            StorageType.INTERNAL -> {
                context.filesDir
            }
            StorageType.EXTERNAL -> {
                if (externalStorageId != null) {
                    getExternalStorageById(externalStorageId)
                } else {
                    getRealExternalStorage()
                }
            }
        }
    }

    /**
     * Obtiene un File utilizable para realizar operaciones de benchmark
     * Para SAF (Android 11+), crea un directorio proxy en cache que redirige al almacenamiento real
     *
     * IMPORTANTE: Este es un workaround temporal. Con SAF, no podemos usar File API directamente
     * para el almacenamiento externo, pero RandomAccessFile lo requiere.
     *
     * Solución: Crear un directorio de trabajo en el almacenamiento externo usando DocumentFile,
     * luego obtener su path real si es posible, o usar cache como fallback.
     */
    fun getWorkingDirectory(type: StorageType, externalStorageId: String?): File? {
        return when (type) {
            StorageType.INTERNAL -> {
                context.filesDir
            }
            StorageType.EXTERNAL -> {
                if (externalStorageId != null) {
                    val storage = getAvailableExternalStorages().firstOrNull { it.id == externalStorageId }

                    when {
                        // Caso 1: Tenemos path directo (Android < 11 o app-specific directory existe)
                        storage?.path != null -> {
                            File(storage.path)
                        }

                        // Caso 2: Tenemos URI de SAF (Android 11+)
                        storage?.uri != null -> {
                            Log.d(TAG, "Attempting to get working directory for SAF storage: ${storage.displayName}")

                            // Primero: Re-intentar getExternalFilesDirs por si Android creó el directorio después del permiso SAF
                            val externalDirs = context.getExternalFilesDirs(null)
                            val appSpecificDir = externalDirs.firstOrNull { dir ->
                                dir != null && storage.id.isNotEmpty() && dir.absolutePath.contains(storage.id)
                            }

                            if (appSpecificDir != null && (appSpecificDir.exists() || appSpecificDir.mkdirs())) {
                                Log.d(TAG, "✓ Found/created app-specific directory: ${appSpecificDir.absolutePath}")
                                appSpecificDir
                            } else {
                                // Segundo: Intentar obtener path real del volumen
                                val realPath = tryGetRealPathFromUri(storage.uri, "MSTestBenchmarks")
                                if (realPath != null) {
                                    Log.d(TAG, "✓ Using real path from SAF URI: ${realPath.absolutePath}")
                                    realPath
                                } else {
                                    // Tercero: Usar DocumentFile + cache fallback
                                    Log.w(TAG, "Cannot access external storage directly with File API")
                                    Log.w(TAG, "Android 11+ Scoped Storage prevents direct file access even with SAF permission")
                                    createCacheFallback(externalStorageId)
                                }
                            }
                        }

                        else -> null
                    }
                } else {
                    getRealExternalStorage()
                }
            }
        }
    }

    /**
     * Intenta obtener el path real de un URI de SAF
     * Esto es un hack y puede no funcionar en todos los dispositivos
     */
    private fun tryGetRealPathFromUri(treeUri: Uri, subdirectory: String): File? {
        return try {
            // Extraer el UUID del volumen del tree URI
            // Formato típico: content://com.android.externalstorage.documents/tree/UUID:path
            val uriPath = treeUri.toString()
            val volumeId = uriPath.substringAfter("/tree/").substringBefore(":")

            // Intentar construir el path real
            // En algunos dispositivos, el almacenamiento externo está montado en /storage/UUID
            val possiblePath = File("/storage/$volumeId/$subdirectory")

            if (possiblePath.exists() || possiblePath.mkdirs()) {
                Log.d(TAG, "Successfully obtained real path from SAF URI: ${possiblePath.absolutePath}")
                possiblePath
            } else {
                Log.w(TAG, "Real path exists but is not accessible: ${possiblePath.absolutePath}")
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not extract real path from SAF URI: ${e.message}")
            null
        }
    }

    /**
     * Crea un directorio fallback en cache para almacenamiento SAF
     * Este directorio estará en almacenamiento interno pero servirá para benchmarks
     */
    private fun createCacheFallback(storageId: String): File {
        val cacheDir = File(context.cacheDir, "external_storage_$storageId")
        if (!cacheDir.exists()) {
            cacheDir.mkdirs()
        }
        Log.w(TAG, "Using cache fallback directory for SAF storage: ${cacheDir.absolutePath}")
        Log.w(TAG, "Note: Benchmark will measure cache performance, not actual external storage")
        return cacheDir
    }
}
