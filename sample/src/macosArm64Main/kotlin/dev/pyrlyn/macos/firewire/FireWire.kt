package dev.pyrlyn.macos.firewire

import kotlinx.cinterop.*
// Kotlin/Native 2.4.21, used for the legacy x64 check, still has these types in platform.IOKit; 2.5.0 dropped them.
import platform.IOKit.*

// FireWire access goes through COM-style plug-in interfaces, so the headers export no functions.
@OptIn(ExperimentalForeignApi::class)
fun nodeAddressLayoutMatches(): Boolean = memScoped {
    val address = alloc<FWAddressStruct>()
    address.nodeID = 0x1234u
    address.addressHi = 0xFFFFu
    address.addressLo = 0xF0000400u
    sizeOf<FWAddressStruct>() == 8L && address.reinterpret<ULongVar>().value == 0xF0000400FFFF1234uL
}
