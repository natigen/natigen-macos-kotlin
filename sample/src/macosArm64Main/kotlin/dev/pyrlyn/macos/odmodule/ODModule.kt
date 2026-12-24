package dev.pyrlyn.macos.odmodule

import kotlinx.cinterop.*
import platform.CoreFoundation.*

@OptIn(ExperimentalForeignApi::class)
fun syntheticStringRoundTrip(): Boolean = memScoped {
    val value = CFStringCreateWithCString(null, "pyrlyn", kCFStringEncodingUTF8) ?: return false
    val buffer = alloc<CPointerVar<ByteVar>>().apply { this.value = null }
    val text = od_cstr_from_cfstring(value, buffer.ptr)?.toKString()
    platform.posix.free(buffer.value)
    CFRelease(value)
    text == "pyrlyn"
}
