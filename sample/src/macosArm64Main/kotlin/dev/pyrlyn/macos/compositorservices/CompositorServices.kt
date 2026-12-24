package dev.pyrlyn.macos.compositorservices

import kotlinx.cinterop.*

@OptIn(ExperimentalForeignApi::class)
fun zeroTimeIsZeroSeconds(): Boolean = cp_time_to_cf_time_interval(cValue()) == 0.0
