package dev.pyrlyn.macos.applearchive

import kotlinx.cinterop.ExperimentalForeignApi

@OptIn(ExperimentalForeignApi::class)
fun emptyHeaderRoundTrip(): Boolean {
    val header = AAHeaderCreate() ?: return false
    try {
        return AAHeaderGetFieldCount(header) == 0u && AAHeaderGetPayloadSize(header) == 0uL
    } finally {
        AAHeaderDestroy(header)
    }
}
