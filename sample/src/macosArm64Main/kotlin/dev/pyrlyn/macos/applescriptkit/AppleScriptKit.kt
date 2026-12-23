package dev.pyrlyn.macos.applescriptkit

import kotlinx.cinterop.*
import platform.Foundation.NSStringFromClass

// Kept as a declaration: the class belongs to Interface Builder plug-ins.
@OptIn(ExperimentalForeignApi::class)
fun pluginObjectClassName(): String = NSStringFromClass(ASKPluginObject)
