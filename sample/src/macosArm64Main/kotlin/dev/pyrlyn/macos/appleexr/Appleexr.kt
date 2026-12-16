package dev.pyrlyn.macos.appleexr

import kotlinx.cinterop.ExperimentalForeignApi

@OptIn(ExperimentalForeignApi::class)
fun exrTypeSizesMatch(): Boolean =
    axr_get_version() > 0u &&
        axr_type_get_size(axr_type_t.axr_type_float) == 4uL &&
        axr_type_get_size(axr_type_t.axr_type_half) == 2uL
