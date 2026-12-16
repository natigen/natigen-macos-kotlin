package dev.pyrlyn.macos.netsnmp

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString

@OptIn(ExperimentalForeignApi::class)
fun versionOnly(): String? = netsnmp_get_version()?.toKString()
