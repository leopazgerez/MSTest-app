package com.lpg.mstest.data.repository

import android.content.Intent
import android.net.Uri
import com.lpg.mstest.data.datasource.StorageDataSource
import com.lpg.mstest.domain.model.DeviceInfo
import com.lpg.mstest.domain.model.ExternalStorageInfo
import com.lpg.mstest.domain.model.StorageType
import com.lpg.mstest.domain.repository.StorageRepository
import javax.inject.Inject

class StorageRepositoryImpl @Inject constructor(
    private val storageDataSource: StorageDataSource
) : StorageRepository {

    override suspend fun getDeviceInfo(): DeviceInfo {
        return storageDataSource.getDeviceInfo()
    }

    override suspend fun hasStoragePermission(): Boolean {
        return storageDataSource.hasStoragePermission()
    }

    override suspend fun hasExternalStorage(): Boolean {
        return storageDataSource.hasExternalStorage()
    }

    override suspend fun requestStoragePermission(): Boolean {
        return storageDataSource.hasStoragePermission()
    }

    override suspend fun getStoragePath(type: StorageType): String? {
        return storageDataSource.getStoragePath(type)?.absolutePath
    }

    override suspend fun getStoragePath(type: StorageType, externalStorageId: String?): String? {
        return storageDataSource.getStoragePath(type, externalStorageId)?.absolutePath
    }

    override suspend fun getAvailableExternalStorages(): List<ExternalStorageInfo> {
        return storageDataSource.getAvailableExternalStorages()
    }

    override suspend fun createAccessIntent(storageId: String): Intent? {
        return storageDataSource.createAccessIntent(storageId)
    }

    override suspend fun registerStorageUri(storageId: String, uri: Uri) {
        storageDataSource.registerStorageUri(storageId, uri)
    }
}