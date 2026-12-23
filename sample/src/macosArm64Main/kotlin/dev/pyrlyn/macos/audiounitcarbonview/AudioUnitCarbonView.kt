package dev.pyrlyn.macos.audiounitcarbonview

import kotlinx.cinterop.ExperimentalForeignApi

// The header declares only constants and callback types; 64-bit macOS has no functions for it.
@OptIn(ExperimentalForeignApi::class)
fun mouseEventConstants(): List<Int> =
    listOf(kAudioUnitCarbonViewEvent_MouseDownInControl, kAudioUnitCarbonViewEvent_MouseUpInControl).map { it.toInt() }
