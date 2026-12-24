package dev.pyrlyn.macos.carbonhelp

import kotlinx.cinterop.*

// Kept as a declaration: a call opens Help Viewer.
@OptIn(ExperimentalForeignApi::class)
fun helpSearchDeclaration() = ::AHSearch
