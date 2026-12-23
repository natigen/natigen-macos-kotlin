package dev.pyrlyn.macos.securityhi

import kotlinx.cinterop.*

// Kept as a declaration: a call opens a window.
@OptIn(ExperimentalForeignApi::class)
fun certificatePanelDeclaration() = ::SecDisplayCertificate
