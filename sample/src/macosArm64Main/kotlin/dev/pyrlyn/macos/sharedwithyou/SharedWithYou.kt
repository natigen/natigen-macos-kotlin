package dev.pyrlyn.macos.sharedwithyou

import kotlinx.cinterop.*
import platform.Foundation.NSStringFromClass

// Kept as a declaration: the center reads content that people shared with the user.
@OptIn(ExperimentalForeignApi::class)
fun highlightCenterClassName(): String = NSStringFromClass(SWHighlightCenter)
