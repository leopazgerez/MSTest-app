package com.lpg.mstest.domain.repository

import android.content.Intent
import android.net.Uri
import com.lpg.mstest.domain.model.DeviceInfo
import com.lpg.mstest.domain.model.ExternalStorageInfo
import com.lpg.mstest.domain.model.StorageType

interface StorageRepository {
    suspend fun getDeviceInfo(): DeviceInfo
    suspend fun hasStoragePermission(): Boolean
    suspend fun hasExternalStorage(): Boolean
    suspend fun requestStoragePermission(): Boolean
    suspend fun getStoragePath(type: StorageType): String?
    suspend fun getStoragePath(type: StorageType, externalStorageId: String?): String?
    suspend fun getAvailableExternalStorages(): List<ExternalStorageInfo>

    // Métodos SAF para Android 11+
    suspend fun createAccessIntent(storageId: String): Intent?
    suspend fun registerStorageUri(storageId: String, uri: Uri)
}