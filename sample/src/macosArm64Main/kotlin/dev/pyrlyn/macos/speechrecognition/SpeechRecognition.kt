package dev.pyrlyn.macos.speechrecognition

import kotlinx.cinterop.*

// Kept as a declaration: a recognizer needs the microphone and a permission.
@OptIn(ExperimentalForeignApi::class)
fun speechItemsDeclaration() = ::SRCountItems
