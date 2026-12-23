package dev.pyrlyn.macos.xcselect

import kotlinx.cinterop.*

// Kept as a declaration: a call can show the developer tools installation dialog.
@OptIn(ExperimentalForeignApi::class)
fun hostSdkPathDeclaration() = ::xcselect_host_sdk_path
