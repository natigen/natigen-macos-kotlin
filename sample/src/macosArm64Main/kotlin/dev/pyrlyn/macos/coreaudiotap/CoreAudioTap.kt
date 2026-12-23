package dev.pyrlyn.macos.coreaudiotap

import kotlinx.cinterop.*

// Only a description: creating the tap itself asks for permission.
@OptIn(ExperimentalForeignApi::class)
fun monoTapIsMono(): Boolean = CATapDescription(monoGlobalTapButExcludeProcesses = emptyList<Any>()).isMono()
