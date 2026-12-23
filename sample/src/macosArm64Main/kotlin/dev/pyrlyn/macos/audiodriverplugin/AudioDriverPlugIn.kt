package dev.pyrlyn.macos.audiodriverplugin

import kotlinx.cinterop.*

// Kept as a declaration: only an audio driver plug-in implements a real call.
@OptIn(ExperimentalForeignApi::class)
fun audioDriverDeclaration() = ::AudioDriverPlugInOpen
