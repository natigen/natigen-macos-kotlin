package dev.pyrlyn.macos.directoryservice

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import platform.posix.free

@OptIn(ExperimentalForeignApi::class)
fun directoryStatusName(status: Int): String? {
    val name = dsCopyDirStatusName(status) ?: return null
    try {
        return name.toKString()
    } finally {
        free(name)
    }
}
