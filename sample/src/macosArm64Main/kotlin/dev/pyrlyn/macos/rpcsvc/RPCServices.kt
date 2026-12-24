package dev.pyrlyn.macos.rpcsvc

import kotlinx.cinterop.*

// Looks up a static message; no NIS server is contacted.
@OptIn(ExperimentalForeignApi::class)
fun ypErrorName(code: Int): String? = yperr_string(code)?.toKString()
