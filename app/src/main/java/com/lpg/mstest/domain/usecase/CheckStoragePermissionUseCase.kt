package com.lpg.mstest.domain.usecase

import com.lpg.mstest.domain.repository.StorageRepository
import javax.inject.Inject

class CheckStoragePermissionUseCase @Inject constructor(
    private val storageRepository: StorageRepository
) {
    suspend operator fun invoke(): Boolean {
        return storageRepository.hasStoragePermission()
    }
}