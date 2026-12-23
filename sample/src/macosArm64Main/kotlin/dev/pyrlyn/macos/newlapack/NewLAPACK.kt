package dev.pyrlyn.macos.newlapack

import kotlinx.cinterop.*

@OptIn(ExperimentalForeignApi::class)
fun dotProductMatches(): Boolean =
    cblas_ddot(3, cValuesOf(1.0, 2.0, 3.0), 1, cValuesOf(4.0, 5.0, 6.0), 1) == 32.0
