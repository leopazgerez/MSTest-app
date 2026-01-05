package com.lpg.mstest.domain.usecase

import com.lpg.mstest.domain.model.DeviceInfo
import com.lpg.mstest.domain.repository.StorageRepository
import javax.inject.Inject

class GetDeviceInfoUseCase @Inject constructor(
    private val storageRepository: StorageRepository
) {
    suspend operator fun invoke(): DeviceInfo {
        return storageRepository.getDeviceInfo()
    }
}