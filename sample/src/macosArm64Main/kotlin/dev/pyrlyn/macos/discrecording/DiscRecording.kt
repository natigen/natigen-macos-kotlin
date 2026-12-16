package dev.pyrlyn.macos.discrecording

import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreFoundation.CFTypeID

@OptIn(ExperimentalForeignApi::class)
fun burnTypeId(): CFTypeID = DRBurnGetTypeID()
