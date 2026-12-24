package dev.pyrlyn.macos.tk

import kotlinx.cinterop.*

// Kept as a declaration: every Tk call goes through a table that only Tk_Init fills, and Tk_Init opens the display.
@OptIn(ExperimentalForeignApi::class)
fun internUidDeclaration() = ::Tk_GetUid
