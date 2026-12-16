package dev.pyrlyn.macos.vda

import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreFoundation.CFStringGetLength

@OptIn(ExperimentalForeignApi::class)
fun configurationWidthKeyLength(): Long? = kVDADecoderConfiguration_Width?.let { CFStringGetLength(it) }
