package dev.pyrlyn.macos.ruby

import kotlinx.cinterop.*

// ruby_scan_oct is a plain parser; starting the Ruby VM is not needed.
@OptIn(ExperimentalForeignApi::class)
fun parseWithoutInterpreter(): Boolean = memScoped {
    val length = alloc<ULongVar>()
    ruby_scan_oct("52".cstr.ptr, 2uL, length.ptr) == 42uL && length.value == 2uL
}
