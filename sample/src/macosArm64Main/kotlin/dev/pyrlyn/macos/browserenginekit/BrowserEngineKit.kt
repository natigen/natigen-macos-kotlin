package dev.pyrlyn.macos.browserenginekit

import kotlinx.cinterop.*
import platform.Foundation.NSStringFromClass

// Kept as a declaration: starting the process needs a browser entitlement.
@OptIn(ExperimentalForeignApi::class)
fun webContentProcessClassName(): String = NSStringFromClass(BEWebContentProcess)
