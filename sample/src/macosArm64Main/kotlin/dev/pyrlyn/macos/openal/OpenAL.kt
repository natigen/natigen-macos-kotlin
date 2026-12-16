package dev.pyrlyn.macos.openal

import kotlinx.cinterop.ExperimentalForeignApi

@OptIn(ExperimentalForeignApi::class)
fun errorCode(): Int = alGetError()
