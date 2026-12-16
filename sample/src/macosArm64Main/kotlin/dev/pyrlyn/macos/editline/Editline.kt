package dev.pyrlyn.macos.editline

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString

@OptIn(ExperimentalForeignApi::class)
fun libraryVersion(): String? = rl_library_version?.toKString()
