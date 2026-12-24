package dev.pyrlyn.macos.instantmessage

import kotlinx.cinterop.*
import platform.Foundation.NSStringFromClass

// Kept as a declaration: its calls talk to the Messages services.
@OptIn(ExperimentalForeignApi::class)
fun messageServiceClassName(): String = NSStringFromClass(IMService)
