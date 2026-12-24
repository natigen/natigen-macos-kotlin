package dev.pyrlyn.macos.arkit

import kotlinx.cinterop.*

// An empty collection: no session is started and no sensor is read.
@OptIn(ExperimentalForeignApi::class)
fun emptyProviderCollection(): Boolean = ar_data_providers_get_count(ar_data_providers_create()) == 0uL
