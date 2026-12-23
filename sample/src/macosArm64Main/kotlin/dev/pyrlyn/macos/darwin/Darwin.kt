package dev.pyrlyn.macos.darwin

import kotlinx.cinterop.*

@OptIn(ExperimentalForeignApi::class)
fun timebaseIsValid(): Boolean = memScoped {
    val info = alloc<mach_timebase_info_data_t>()
    mach_timebase_info(info.ptr) == 0 && info.numer > 0u && info.denom > 0u
}
