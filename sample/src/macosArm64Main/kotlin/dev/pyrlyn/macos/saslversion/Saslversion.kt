package dev.pyrlyn.macos.saslversion

import kotlinx.cinterop.*

@OptIn(ExperimentalForeignApi::class)
fun versionMetadataMatches(): Boolean = memScoped {
    val implementation = alloc<CPointerVar<ByteVar>>()
    val version = alloc<CPointerVar<ByteVar>>()
    val major = alloc<IntVar>()
    val minor = alloc<IntVar>()
    val step = alloc<IntVar>()
    sasl_version_info(implementation.ptr, version.ptr, major.ptr, minor.ptr, step.ptr, null)
    !implementation.value?.toKString().isNullOrEmpty() &&
        !version.value?.toKString().isNullOrEmpty() &&
        major.value == SASL_VERSION_MAJOR && minor.value >= 0 && step.value >= 0
}
