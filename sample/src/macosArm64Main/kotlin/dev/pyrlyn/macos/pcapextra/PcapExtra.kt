package dev.pyrlyn.macos.pcapextra

import kotlinx.cinterop.*

@OptIn(ExperimentalForeignApi::class)
fun linkHeaderLayoutMatches(): Boolean =
    sizeOf<sll_header>() == SLL_HDR_LEN.toLong() && sizeOf<sll2_header>() == SLL2_HDR_LEN.toLong()
