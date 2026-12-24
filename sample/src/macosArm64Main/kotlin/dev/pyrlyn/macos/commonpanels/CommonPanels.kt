package dev.pyrlyn.macos.commonpanels

import kotlinx.cinterop.*

// Kept as a declaration: a call can start the window server connection.
@OptIn(ExperimentalForeignApi::class)
fun fontPanelDeclaration() = ::FPIsFontPanelVisible
