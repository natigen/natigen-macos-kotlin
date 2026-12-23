package dev.pyrlyn.macos.syncservices

import kotlinx.cinterop.*
import platform.Foundation.NSStringFromClass

// Kept as a declaration: its calls talk to the sync server.
@OptIn(ExperimentalForeignApi::class)
fun syncManagerClassName(): String = NSStringFromClass(ISyncManager)
