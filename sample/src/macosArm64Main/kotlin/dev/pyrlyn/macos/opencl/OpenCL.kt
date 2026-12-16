package dev.pyrlyn.macos.opencl

import kotlinx.cinterop.ExperimentalForeignApi

@OptIn(ExperimentalForeignApi::class)
fun invalidArgumentStatus(): Int = clGetPlatformIDs(0u, null, null)
