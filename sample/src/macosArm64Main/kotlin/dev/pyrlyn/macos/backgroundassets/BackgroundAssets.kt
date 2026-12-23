package dev.pyrlyn.macos.backgroundassets

import kotlinx.cinterop.*

@OptIn(ExperimentalForeignApi::class)
fun sizeCalculationMethodsDiffer(): Boolean = BASizeCalculationMethod.entries.map { it.value }.distinct().size == BASizeCalculationMethod.entries.size
