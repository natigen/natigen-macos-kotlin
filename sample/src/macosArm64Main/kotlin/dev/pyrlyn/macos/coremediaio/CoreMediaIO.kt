package dev.pyrlyn.macos.coremediaio

import kotlinx.cinterop.*
import platform.CoreFoundation.CFRelease
import platform.CoreMedia.CMSampleBufferRefVar

@OptIn(ExperimentalForeignApi::class)
fun syntheticMarkerSequence(sequence: ULong): ULong? = memScoped {
    val out = alloc<CMSampleBufferRefVar>()
    out.value = null
    val status = CMIOSampleBufferCreateNoDataMarker(null, kCMIOSampleBufferNoDataEvent_Unknown, null, sequence, 0u, out.ptr)
    val marker = out.value
    if (status != 0 || marker == null) return@memScoped null
    try {
        CMIOSampleBufferGetSequenceNumber(marker)
    } finally {
        CFRelease(marker)
    }
}
