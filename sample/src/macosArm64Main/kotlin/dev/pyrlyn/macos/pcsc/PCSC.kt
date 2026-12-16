package dev.pyrlyn.macos.pcsc

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString

@OptIn(ExperimentalForeignApi::class)
fun statusDescription(status: Int): String? = pcsc_stringify_error(status)?.toKString()
