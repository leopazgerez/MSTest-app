package com.lpg.mstest.data.storage

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.io.InputStream
import java.io.OutputStream

/**
 * Abstracción que unifica el acceso a File (Android < 11) y DocumentFile (Android 11+ con SAF)
 *
 * NOTA: Para operaciones de RandomAccessFile, el cliente debe usar getFile() que
 * creará una copia temporal si es necesario.
 */
sealed class StorageAccessor {

    /**
     * Crea un archivo/documento con el nombre especificado
     */
    abstract fun createFile(fileName: String, mimeType: String = "application/octet-stream"): StorageAccessor?

    /**
     * Abre InputStream para lectura
     */
    abstract fun openInputStream(): InputStream?

    /**
     * Abre OutputStream para escritura
     */
    abstract fun openOutputStream(): OutputStream?

    /**
     * Verifica si el archivo existe
     */
    abstract fun exists(): Boolean

    /**
     * Elimina el archivo
     */
    abstract fun delete(): Boolean

    /**
     * Obtiene el tamaño del archivo en bytes
     */
    abstract fun length(): Long

    /**
     * Obtiene un File real. Si es DocumentFile, crea una copia temporal.
     * Útil para operaciones que requieren File (como RandomAccessFile)
     */
    abstract fun getFile(context: Context): File?

    /**
     * Obtiene un nombre de visualización
     */
    abstract fun getName(): String?

    /**
     * Implementación basada en File API (Android < 11 o directorios app-specific)
     */
    class FileBasedAccessor(private val directory: File) : StorageAccessor() {

        private var currentFile: File? = null

        override fun createFile(fileName: String, mimeType: String): StorageAccessor? {
            currentFile = File(directory, fileName)
            return this
        }

        override fun openInputStream(): InputStream? {
            return currentFile?.inputStream()
        }

        override fun openOutputStream(): OutputStream? {
            return currentFile?.outputStream()
        }

        override fun exists(): Boolean {
            return currentFile?.exists() ?: false
        }

        override fun delete(): Boolean {
            return currentFile?.delete() ?: false
        }

        override fun length(): Long {
            return currentFile?.length() ?: 0L
        }

        override fun getFile(context: Context): File? {
            return currentFile
        }

        override fun getName(): String? {
            return currentFile?.name
        }

        fun getDirectory(): File = directory
    }

    /**
     * Implementación basada en DocumentFile (Android 11+ con SAF)
     */
    class DocumentBasedAccessor(
        private val context: Context,
        private val documentDirectory: DocumentFile
    ) : StorageAccessor() {

        private var currentDocument: DocumentFile? = null

        override fun createFile(fileName: String, mimeType: String): StorageAccessor? {
            // Primero buscar si ya existe
            currentDocument = documentDirectory.findFile(fileName) ?: documentDirectory.createFile(mimeType, fileName)
            return if (currentDocument != null) this else null
        }

        override fun openInputStream(): InputStream? {
            return currentDocument?.uri?.let { context.contentResolver.openInputStream(it) }
        }

        override fun openOutputStream(): OutputStream? {
            return currentDocument?.uri?.let { context.contentResolver.openOutputStream(it) }
        }

        override fun exists(): Boolean {
            return currentDocument?.exists() ?: false
        }

        override fun delete(): Boolean {
            return currentDocument?.delete() ?: false
        }

        override fun length(): Long {
            return currentDocument?.length() ?: 0L
        }

        override fun getFile(context: Context): File? {
            // Para DocumentFile, crear una copia temporal en cache
            // Esto es necesario para operaciones que requieren File como RandomAccessFile
            val document = currentDocument ?: return null

            val tempFile = File(context.cacheDir, "temp_${System.currentTimeMillis()}_${document.name}")

            try {
                context.contentResolver.openInputStream(document.uri)?.use { input ->
                    tempFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                return tempFile
            } catch (e: Exception) {
                tempFile.delete()
                return null
            }
        }

        override fun getName(): String? {
            return currentDocument?.name
        }

        fun getDocumentDirectory(): DocumentFile = documentDirectory
    }

    companion object {
        /**
         * Factory method para crear el accessor apropiado según la versión de Android y disponibilidad
         */
        fun from(context: Context, path: String?, uri: Uri?): StorageAccessor? {
            return when {
                // Si tenemos un path directo (Android < 11 o app-specific directory)
                path != null -> {
                    val directory = File(path)
                    if (directory.exists() || directory.mkdirs()) {
                        FileBasedAccessor(directory)
                    } else null
                }
                // Si tenemos un URI de SAF (Android 11+)
                uri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                    val documentDir = DocumentFile.fromTreeUri(context, uri)
                    if (documentDir?.exists() == true && documentDir.isDirectory) {
                        DocumentBasedAccessor(context, documentDir)
                    } else null
                }
                else -> null
            }
        }
    }
}
