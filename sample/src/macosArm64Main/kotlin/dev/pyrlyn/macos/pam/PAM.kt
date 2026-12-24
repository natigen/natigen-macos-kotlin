package dev.pyrlyn.macos.pam

import kotlinx.cinterop.*

// Looks up a static message; no PAM transaction or authentication starts.
@OptIn(ExperimentalForeignApi::class)
fun pamSuccessMessage(): String? = pam_strerror(null, PAM_SUCCESS.toInt())?.toKString()
