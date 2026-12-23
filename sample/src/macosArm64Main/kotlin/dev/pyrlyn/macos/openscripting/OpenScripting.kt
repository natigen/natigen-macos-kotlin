package dev.pyrlyn.macos.openscripting

import kotlinx.cinterop.*

// Kept as a declaration: the result needs a compiled script handle.
@OptIn(ExperimentalForeignApi::class)
fun scriptStorageDeclaration() = ::OSAGetStorageType
