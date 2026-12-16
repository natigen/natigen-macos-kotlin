package dev.pyrlyn.macos.ldap

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString

@OptIn(ExperimentalForeignApi::class)
fun errorDescription(code: Int): String? = ldap_err2string(code)?.toKString()
