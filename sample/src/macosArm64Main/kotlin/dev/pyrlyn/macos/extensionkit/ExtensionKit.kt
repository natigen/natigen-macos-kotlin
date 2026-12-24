package dev.pyrlyn.macos.extensionkit

import kotlinx.cinterop.*
import platform.Foundation.NSStringFromClass

// Kept as a declaration: the controller shows a view of another app.
@OptIn(ExperimentalForeignApi::class)
fun hostViewControllerClassName(): String = NSStringFromClass(EXHostViewController)
