package dev.pyrlyn.macos.icadevices

import kotlinx.cinterop.*

// Kept as a declaration: a call talks to image capture devices.
@OptIn(ExperimentalForeignApi::class)
fun deviceListDeclaration() = ::ICAGetDeviceList
