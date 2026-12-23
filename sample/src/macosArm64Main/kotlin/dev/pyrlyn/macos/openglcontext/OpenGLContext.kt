package dev.pyrlyn.macos.openglcontext

import kotlinx.cinterop.*

// Kept as a declaration: the call needs an OpenGL context.
@OptIn(ExperimentalForeignApi::class)
fun perspectiveDeclaration() = ::gluPerspectiveCTX
