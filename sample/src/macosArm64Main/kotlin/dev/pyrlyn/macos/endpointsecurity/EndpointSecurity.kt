package dev.pyrlyn.macos.endpointsecurity

import kotlinx.cinterop.*

// Kept as a declaration: clients need an Apple entitlement and root, and messages come only from a client.
@OptIn(ExperimentalForeignApi::class)
fun retainMessageDeclaration() = ::es_retain_message
