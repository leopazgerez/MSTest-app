package com.lpg.mstest.domain.model

data class DeviceInfo(
    val model: String,
    val manufacturer: String,
    val androidVersion: String,
    val totalInternalStorageGB: Double,
    val availableInternalStorageGB: Double,
    val totalExternalStorageGB: Double?,
    val availableExternalStorageGB: Double?,
    val externalStorgeInfo: ExternalStorageInfo?
)