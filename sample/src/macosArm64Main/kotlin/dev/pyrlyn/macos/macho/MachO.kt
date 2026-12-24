package dev.pyrlyn.macos.macho

import kotlinx.cinterop.*
import platform.darwin.CPU_TYPE_ARM64

@OptIn(ExperimentalForeignApi::class)
fun syntheticArchitectureLookup(): Boolean = memScoped {
    val type = alloc<IntVar>()
    val subtype = alloc<IntVar>()
    macho_cpu_type_for_arch_name("arm64", type.ptr, subtype.ptr) && type.value == CPU_TYPE_ARM64 &&
        !macho_cpu_type_for_arch_name("not-an-architecture", type.ptr, subtype.ptr)
}

// The block runs before the call returns. Every macOS has this file.
@OptIn(ExperimentalForeignApi::class)
fun sliceCount(): Int {
    var slices = 0
    val error = macho_for_each_slice("/usr/lib/dyld") { _, _, _, _ -> slices++ }
    return if (error == 0) slices else -1
}
