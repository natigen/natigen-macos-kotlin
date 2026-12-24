package dev.pyrlyn.macos.inputmethodkit

import kotlinx.cinterop.*
import platform.Foundation.NSStringFromClass

// Kept as a declaration: a server needs an input method bundle and a connection name.
@OptIn(ExperimentalForeignApi::class)
fun inputServerClassName(): String = NSStringFromClass(IMKServer)
