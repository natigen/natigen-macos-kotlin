package dev.pyrlyn.macos.xar

import kotlinx.cinterop.ExperimentalForeignApi

@OptIn(ExperimentalForeignApi::class)
fun syntheticIteratorMatches(): Boolean {
    if (XAR_HEADER_MAGIC != 0x78617221 || XAR_VERSION.isEmpty()) return false
    val iterator = xar_iter_new() ?: return false
    // A local iterator allocation only; no archive, file or extraction operation.
    xar_iter_free(iterator)
    return true
}
