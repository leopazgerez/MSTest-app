package com.lpg.mstest.domain.model

enum class BufferSize(val bytes: Int, val displayName: String) {
    SIZE_4KB(4 * 1024, "4 KB"),
    SIZE_128KB(128 * 1024, "128 KB"),
    SIZE_1MB(1024 * 1024, "1 MB"),
    SIZE_4MB(4 * 1024 * 1024, "4 MB");

    companion object {
        fun fromBytes(bytes: Int): BufferSize? {
            return entries.find { it.bytes == bytes }
        }
    }
}