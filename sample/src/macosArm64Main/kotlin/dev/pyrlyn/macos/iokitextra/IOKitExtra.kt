package dev.pyrlyn.macos.iokitextra

import kotlinx.cinterop.*

// The NVMe specification fixes the SMART / Health Information log page at 512 bytes, with the percentage used in byte 5.
@OptIn(ExperimentalForeignApi::class)
fun smartLogLayoutMatches(): Boolean = memScoped {
    val log = alloc<NVMeSMARTData>()
    log.PERCENTAGE_USED = 42u
    sizeOf<NVMeSMARTData>() == 512L && log.ptr.reinterpret<UByteVar>()[5] == 42u.toUByte()
}
