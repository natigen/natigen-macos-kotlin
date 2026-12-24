package dev.pyrlyn.macos.dvdplayback

import kotlinx.cinterop.*

// Kept as a declaration: SDK 27 marks the framework obsolete, and a session needs a DVD drive.
@OptIn(ExperimentalForeignApi::class)
fun hasMediaDeclaration() = ::DVDHasMedia
