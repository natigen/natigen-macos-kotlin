package dev.pyrlyn.macos.tcl

import kotlinx.cinterop.*

@OptIn(ExperimentalForeignApi::class)
fun version(): Triple<Int, Int, Int> = memScoped {
    val major = alloc<IntVar>()
    val minor = alloc<IntVar>()
    val patch = alloc<IntVar>()
    Tcl_GetVersion(major.ptr, minor.ptr, patch.ptr, null)
    Triple(major.value, minor.value, patch.value)
}
