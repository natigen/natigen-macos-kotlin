package dev.pyrlyn.macos.hvf

import kotlinx.cinterop.ExperimentalForeignApi

@OptIn(ExperimentalForeignApi::class)
fun rendererStorageSize(): ULong = HVF_part_renderer_storage_size()
