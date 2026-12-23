package dev.pyrlyn.macos.twain

import kotlinx.cinterop.*

// Kept as a declaration: a call loads the scanner data source manager.
@OptIn(ExperimentalForeignApi::class)
fun entryPointDeclaration() = ::DSM_Entry
