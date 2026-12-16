package dev.pyrlyn.macos.lsm

import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreFoundation.CFTypeID

@OptIn(ExperimentalForeignApi::class)
fun mapTypeId(): CFTypeID = LSMMapGetTypeID()
