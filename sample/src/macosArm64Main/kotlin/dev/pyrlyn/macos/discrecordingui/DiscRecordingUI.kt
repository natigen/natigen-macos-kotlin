package dev.pyrlyn.macos.discrecordingui

import kotlinx.cinterop.*

// Kept as a declaration: sessions open panels and need a disc drive.
@OptIn(ExperimentalForeignApi::class)
fun eraseSessionDeclaration() = ::DREraseSessionGetTypeID
