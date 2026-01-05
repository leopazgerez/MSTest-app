package com.lpg.mstest.domain.model

import android.net.Uri

data class ExternalStorageInfo(
    val id: String, // UUID o identificador único
    val displayName: String, // "SD Card Samsung", "USB SanDisk"
    val path: String?, // Path directo para Android < 11, null para Android 11+ sin acceso
    val uri: Uri? = null, // URI de SAF para Android 11+
    val totalSpaceGB: Double?,
    val availableSpaceGB: Double?,
    val isRemovable: Boolean,
    val isPrimary: Boolean,
    val requiresAccessRequest: Boolean = false // true si necesita solicitar acceso SAF en Android 11+
)